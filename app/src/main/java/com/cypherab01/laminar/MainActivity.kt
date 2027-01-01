package com.cypherab01.laminar

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.app.Activity
import android.app.KeyguardManager
import android.os.PowerManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cypherab01.laminar.ui.home.HomeMotion
import com.cypherab01.laminar.ui.home.HomeTransitions
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cypherab01.laminar.data.AppEntry
import com.cypherab01.laminar.data.Slot
import com.cypherab01.laminar.data.MAX_DOCK
import com.cypherab01.laminar.data.QuickAction
import com.cypherab01.laminar.data.Zone
import com.cypherab01.laminar.ui.AccessibilityDisclosureDialog
import com.cypherab01.laminar.ui.GlanceCardDialog
import com.cypherab01.laminar.ui.gate.CodeGateScreen
import com.cypherab01.laminar.ui.home.AppDragState
import com.cypherab01.laminar.ui.home.DraggedIcon
import com.cypherab01.laminar.ui.home.Drop
import com.cypherab01.laminar.ui.home.applyDrop
import com.cypherab01.laminar.ui.home.HomeScreen
import com.cypherab01.laminar.ui.home.DragActions
import com.cypherab01.laminar.ui.search.SearchOverlay
import com.cypherab01.laminar.ui.search.SearchReveal
import com.cypherab01.laminar.ui.settings.SettingsCallbacks
import com.cypherab01.laminar.ui.settings.SettingsScreen
import com.cypherab01.laminar.ui.UndoToast
import com.cypherab01.laminar.ui.GoogleMissingDialog
import com.cypherab01.laminar.ui.LimitReachedDialog
import com.cypherab01.laminar.system.TileRequests
import com.cypherab01.laminar.ui.search.AppListInfo
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import com.cypherab01.laminar.ui.setup.OnboardingScreen
import com.cypherab01.laminar.ui.setup.PermissionActions
import com.cypherab01.laminar.ui.theme.LaminarTheme
import com.cypherab01.laminar.ui.theme.LocalLaminarColors
import com.cypherab01.laminar.ui.theme.MeshBackground
import com.cypherab01.laminar.ui.theme.palette

class MainActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()
    private var resumeTick by mutableIntStateOf(0)

    /** Home content's open / return / lock / unlock motion (ui/home/HomeTransitions.kt). */
    private val transitions = HomeTransitions()
    /** Home was fully hidden (onStop): the next resume plays an enter motion. */
    private var hidden = false
    /** Motion for that next enter: UNLOCK when home was hidden by the screen going off. */
    private var nextEnter = HomeMotion.APP
    private var unlockWait: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (leaveStrayTask()) return
        setContent {
            LaminarTheme {
                // Over a raw system wallpaper, overlays need a heavier scrim (blur may be unavailable).
                val settings by vm.settings.collectAsStateWithLifecycle()
                val base = LocalLaminarColors.current
                // Built-in backgrounds bring their own accent (one per background, DESIGN.md §5).
                val mesh = settings.background.palette(base.isDark)
                val colors = if (mesh == null) {
                    base.copy(overlayScrim = base.overlayScrim.copy(alpha = 0.6f))
                } else {
                    base.copy(accent = mesh.accent)
                }
                CompositionLocalProvider(LocalLaminarColors provides colors) {
                    LauncherRoot(vm, resumeTick, transitions, ::setWallpaperBlur, ::setShowWallpaper)
                }
            }
        }
        // Setup just finished, or Laminar became the home app, in a task that isn't the home task.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                vm.settings.map { it.onboarded }.distinctUntilChanged().collect { if (it) leaveStrayTask() }
            }
        }
        // An app was opened from home: home scales back and fades behind its opening window, like
        // Pixel Launcher. Not tied to RESUMED: Laminar pauses right away and the motion must finish.
        // If Laminar is somehow still in front a moment later, home comes back.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.launched.collect {
                    lifecycleScope.launch {
                        transitions.leave(HomeMotion.APP)
                        delay(LAUNCH_FAILSAFE_MS)
                        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            transitions.enter(HomeMotion.APP, fromHidden = false)
                        }
                    }
                }
            }
        }
    }

    /**
     * Opened from its icon (Play's Open button, another launcher), Laminar runs in an ordinary task, and Android's
     * recents show that task while it's in front even though it's excluded: a blank card that can't be tapped.
     * Only the real home task is never listed, so as the default home app, move there and drop this task.
     */
    private fun leaveStrayTask(): Boolean {
        if (intent.hasCategory(Intent.CATEGORY_HOME) || !vm.settings.value.onboarded || !vm.isDefaultHome()) return false
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
        )
        finishAndRemoveTask()
        return true
    }

    /**
     * Blurs the wallpaper behind the window (Android 12+, when the device allows cross-window
     * blur — it's off in battery saver and on some low-end devices). This is what turns the
     * translucent overlays into real frosted glass. Below that, the scrim alone keeps text legible.
     */
    private fun setWallpaperBlur(radiusPx: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (!windowManager.isCrossWindowBlurEnabled) return
        window.setBackgroundBlurRadius(radiusPx)
    }

    /** Built-in backgrounds draw their own gradient, so the system wallpaper isn't composited at all. */
    private fun setShowWallpaper(show: Boolean) {
        val flag = WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER
        if (show) window.addFlags(flag) else window.clearFlags(flag)
    }

    override fun onStart() {
        super.onStart()
        vm.onScreen(true)
        vm.mediaRepo.start()
        vm.deviceStatusRepo.start()
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        // Also when home was left gone without a stop (a phone that only pauses at screen off).
        if (hidden || transitions.isAway) {
            hidden = false
            playEnter()
        }
        vm.refresh()
        if (TileRequests.takeAccessibility()) vm.showAccessibilityDisclosure()
        // Notification access may have just been granted in Settings.
        vm.mediaRepo.start()
    }

    /**
     * Back from an app → the content settles in. Screen was off → it rises in on unlock; while the
     * lock screen is still up (some phones resume home behind it) it waits hidden, checking
     * cheaply until the keyguard goes away, so the motion plays as the lock screen leaves.
     */
    private fun playEnter() {
        unlockWait?.cancel()
        val keyguard = getSystemService(KeyguardManager::class.java)
        unlockWait = lifecycleScope.launch {
            if (nextEnter == HomeMotion.UNLOCK && keyguard?.isKeyguardLocked == true) {
                transitions.hold(HomeMotion.UNLOCK)
                while (keyguard.isKeyguardLocked) delay(UNLOCK_POLL_MS)
            }
            transitions.enter(nextEnter)
        }
    }

    override fun onPause() {
        super.onPause()
        unlockWait?.cancel()
        // Screen going off (power button, double-tap lock, timeout) → coming back is an unlock.
        val interactive = getSystemService(PowerManager::class.java)?.isInteractive ?: true
        nextEnter = if (interactive) HomeMotion.APP else HomeMotion.UNLOCK
    }

    override fun onStop() {
        hidden = true
        vm.lockHidden()
        vm.onScreen(false)
        vm.mediaRepo.stop()
        vm.deviceStatusRepo.stop()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home pressed while Laminar is already in front: return to the plain home page.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            vm.onHomePressed()
        }
    }
}

private const val BLUR_RADIUS_PX = 80

/** After opening an app, home comes back if Laminar is still in front this long after. */
private const val LAUNCH_FAILSAFE_MS = 900L
/** How often to check whether the lock screen has gone while home waits to rise in. */
private const val UNLOCK_POLL_MS = 50L

/** A role-dialog result faster than this means the system refused to show it (declined twice before). */
private const val HOME_DIALOG_AUTO_DENY_MS = 600L

@Composable
private fun LauncherRoot(
    vm: LauncherViewModel,
    resumeTick: Int,
    transitions: HomeTransitions,
    setBlur: (Int) -> Unit,
    setShowWallpaper: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalLaminarColors.current
    val overlay by vm.overlay.collectAsStateWithLifecycle()
    val gated by vm.gated.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val visibleApps by vm.visibleApps.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val appsByKey by vm.appsByKey.collectAsStateWithLifecycle()
    val actionStates by vm.actionStates.collectAsStateWithLifecycle()
    val usageByPackage by vm.usageByPackage.collectAsStateWithLifecycle()
    val accessibilityDisclosure by vm.accessibilityDisclosure.collectAsStateWithLifecycle()
    val hiddenUnlocked by vm.hiddenUnlocked.collectAsStateWithLifecycle()
    val removed by vm.removed.collectAsStateWithLifecycle()
    val googleMissing by vm.googleMissing.collectAsStateWithLifecycle()
    val addedTiles by vm.addedTiles.collectAsStateWithLifecycle()
    val blocked by vm.blocked.collectAsStateWithLifecycle()
    val suggested by vm.suggested.collectAsStateWithLifecycle()
    val opensToday by vm.opensToday.collectAsStateWithLifecycle()

    val azRows by vm.azRows.collectAsStateWithLifecycle()
    val drag = remember { AppDragState() }
    val listInfo = remember(settings.showPackageNames, settings.showOpens, settings.appLimits, opensToday, usageByPackage) {
        val day = LocalDate.now().toEpochDay()
        AppListInfo(settings.showPackageNames, settings.showOpens, opensToday, usageByPackage,
            settings.appLimits.mapValues { it.value.on(day) }.filterValues { it > 0 })
    }
    val reveal = remember { SearchReveal() }
    val onDrop: (Drop?) -> Unit = remember {
        { drop ->
            drop?.let(vm::applyDrop)
            // A drag out of search always ends on the home page.
            if (vm.overlay.value == Overlay.SEARCH) vm.closeOverlay()
        }
    }

    var editingGlance by remember { mutableStateOf<Int?>(null) }
    // Keep the last gated app so the code screen can animate out after it clears.
    var lastGated by remember { mutableStateOf<AppEntry?>(null) }
    if (gated != null) lastGated = gated

    val dark = colors.isDark
    val mesh = settings.background.palette(dark)
    val useWallpaper = mesh == null
    LaunchedEffect(useWallpaper) { setShowWallpaper(useWallpaper) }
    // "Also set as phone wallpaper": follows the background (and light/dark) wherever it changes.
    LaunchedEffect(settings.background, settings.setAsWallpaper, dark) { vm.syncWallpaper(dark) }

    // Animate the wallpaper blur in/out with the overlays (radius changes are cheap on 12+).
    // Only meaningful with the system wallpaper; built-in backgrounds are already soft.
    // Search is finger-driven: its blur follows the reveal progress frame by frame instead.
    val blurred = useWallpaper && ((overlay != Overlay.NONE && overlay != Overlay.SEARCH) || !settings.onboarded)
    val blur = remember { Animatable(0f) }
    LaunchedEffect(blurred) { blur.animateTo(if (blurred) BLUR_RADIUS_PX.toFloat() else 0f, tween(220)) }
    LaunchedEffect(useWallpaper) {
        snapshotFlow {
            val searchBlur = if (useWallpaper) reveal.progress.value * BLUR_RADIUS_PX else 0f
            maxOf(blur.value, searchBlur).toInt()
        }.collect { setBlur(it) }
    }

    fun start(intent: Intent) {
        runCatching { context.startActivity(intent) }
    }

    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refresh() }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.refresh()
        vm.refreshWeather(force = true)
    }
    // Default home app. The role dialog only appears when launched for a result. Android stops
    // showing it after the user declines it twice and answers "cancelled" at once; an
    // instant non-OK result therefore falls back to the system's Default home app page.
    val homeRequestedAt = remember { longArrayOf(0L) }
    val homeRole = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        vm.refresh()
        val instant = SystemClock.elapsedRealtime() - homeRequestedAt[0] < HOME_DIALOG_AUTO_DENY_MS
        if (result.resultCode != Activity.RESULT_OK && instant) start(vm.homeSettingsIntent())
    }
    val requestDefaultHome: () -> Unit = {
        val intent = vm.defaultHomeRoleIntent()
        if (intent == null) {
            start(vm.homeSettingsIntent())
        } else {
            homeRequestedAt[0] = SystemClock.elapsedRealtime()
            runCatching { homeRole.launch(intent) }.onFailure { start(vm.homeSettingsIntent()) }
            Unit
        }
    }
    // Hidden apps: the phone's own fingerprint / PIN screen. Anything but a confirmed result stays locked.
    val confirmOwner = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) vm.unlockHidden()
    }
    val requestUnlockHidden: () -> Unit = {
        val intent = vm.confirmOwnerIntent()
        if (intent == null) vm.unlockHidden() else runCatching { confirmOwner.launch(intent) }
    }
    // Google's own search widget: Android asks once whether Laminar may show widgets.
    val bindWidget = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        vm.onGoogleWidgetAnswer(result.resultCode == Activity.RESULT_OK)
    }
    val setGoogleStyle: (Boolean) -> Unit = { widget ->
        vm.setGoogleStyle(widget)?.let { intent ->
            runCatching { bindWidget.launch(intent) }.onFailure { vm.onGoogleWidgetAnswer(false) }
        }
    }
    val requestCalendar = { calendarPermission.launch(Manifest.permission.READ_CALENDAR) }
    val requestLocation = { locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
    val permissionActions = remember {
        PermissionActions(
            defaultHome = requestDefaultHome,
            usageAccess = { start(vm.usageAccessIntent()) },
            calendar = requestCalendar,
            location = requestLocation,
            notificationAccess = { start(vm.notificationAccessIntent()) },
            // Settings → Setup shows the disclosure first; the setup guide's card is the disclosure itself.
            accessibility = vm::showAccessibilityDisclosure,
            accessibilitySettings = { start(vm.accessibilityIntent()) },
            writeSettings = { start(vm.writeSettingsIntent()) },
        )
    }

    // Always enabled: a launcher is the root of its own task, so letting Back fall through to the
    // system would move the task to the back (and play the back-to-home animation), making the
    // home screen look like it closes and reopens. On the plain home page Back does nothing.
    BackHandler(enabled = true) {
        when {
            gated != null -> vm.onGateDismissed()
            overlay != Overlay.NONE -> vm.closeOverlay()
        }
    }

    // Runs home's open / return / lock / unlock motion in composition (it needs the frame clock).
    transitions.Drive()

    Box(Modifier.fillMaxSize()) {
        if (mesh != null) {
            MeshBackground(mesh, Modifier.fillMaxSize())
        } else {
            // Light scrim keeps text legible on any wallpaper.
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colors.scrimTop, colors.scrimBottom))))
        }

        HomeScreen(
            vm = vm,
            resumeTick = resumeTick,
            transitions = transitions,
            onEditGlance = { editingGlance = it },
            drag = drag,
            reveal = reveal,
            onDrop = onDrop,
            onRequestCalendar = requestCalendar,
            onRequestLocation = requestLocation,
            onOpenUsageAccess = { start(vm.usageAccessIntent()) },
        )

        // Always composed (parked off-screen when closed) so it opens instantly.
        SearchOverlay(
            visible = overlay == Overlay.SEARCH,
            reveal = reveal,
            apps = visibleApps,
            azRows = azRows,
            usageMs = usageByPackage,
            suggested = suggested,
            info = listInfo,
            drag = drag,
            onLaunch = vm::launch,
            onDrop = onDrop,
            onClose = vm::closeOverlay,
        )

        AnimatedVisibility(visible = overlay == Overlay.SETTINGS, enter = fadeIn(), exit = fadeOut()) {
            SettingsScreen(
                settings = settings,
                permissions = permissions,
                apps = apps,
                visibleApps = visibleApps,
                hiddenUnlocked = hiddenUnlocked,
                opensToday = opensToday,
                addedTiles = addedTiles,
                dialerPackage = vm.dialerPackage,
                actions = permissionActions,
                callbacks = SettingsCallbacks(
                    onSetClock = vm::setClock,
                    onSetAction = { action, on ->
                        val item = Slot.Action(action)
                        if (on) vm.add(Zone.HOME, item) else { vm.remove(Zone.HOME, item); vm.remove(Zone.DOCK, item) }
                    },
                    onSetWidget = vm::setWidgetVisible,
                    onSetBackground = vm::setBackground,
                    onSetDailyBackground = vm::setDailyBackground,
                    onSetDailyFilter = vm::setDailyFilter,
                    onSetSetAsWallpaper = vm::setSetAsWallpaper,
                    onEditGlance = { editingGlance = it },
                    onSetTodayRows = vm::setTodayRows,
                    onSetWeekStart = vm::setWeekStart,
                    onSetTodayOnlyWithEvents = vm::setTodayOnlyWithEvents,
                    onSetCalendar = vm::setCalendar,
                    onSetShowOtherDate = vm::setShowOtherDate,
                    onSetShowLabels = vm::setShowLabels,
                    onSetGoogleSearchBar = vm::setGoogleSearchBar,
                    onSetGoogleStyle = setGoogleStyle,
                    onSetSuggestApps = vm::setSuggestApps,
                    onSetShowOpens = vm::setShowOpens,
                    onSetShowPackageNames = vm::setShowPackageNames,
                    onChooseLimited = vm::chooseLimited,
                    onSetLimit = vm::setLimit,
                    onAddTile = vm::addTile,
                    onSetHomeColumns = { vm.setHomeColumns(it) },
                    onUngate = { vm.setGated(it, false) },
                    onSetGated = vm::setGatedPackages,
                    onSetHidden = vm::setHiddenApps,
                    onUnlockHidden = requestUnlockHidden,
                    onLaunch = vm::launch,
                    onChooseHome = { vm.chooseHomeApps(it, drag.homeCellCount) },
                    onChooseDock = vm::chooseDockApps,
                    onRunSetup = {
                        vm.closeOverlay()
                        vm.setOnboarded(false)
                    },
                    onClose = vm::closeOverlay,
                ),
                homeCellCount = drag.homeCellCount,
            )
        }

        AnimatedVisibility(
            visible = gated != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            val app = lastGated ?: return@AnimatedVisibility
            CodeGateScreen(
                app = app,
                usageTodayMs = vm.usageToday(app.packageName),
                onPass = vm::onGatePassed,
                onDismiss = vm::onGateDismissed,
            )
        }

        AnimatedVisibility(visible = !settings.onboarded, enter = fadeIn(), exit = fadeOut()) {
            OnboardingScreen(
                status = permissions,
                actions = permissionActions,
                settings = settings,
                apps = visibleApps,
                homeCellCount = drag.homeCellCount,
                onChooseHome = { vm.chooseHomeApps(it, drag.homeCellCount) },
                onChooseDock = vm::chooseDockApps,
                onFinish = { vm.setOnboarded(true) },
            )
        }

        DragActions(drag)
        DraggedIcon(drag)
        UndoToast(removed, onUndo = vm::undoRemove, onTimeout = vm::dismissRemoved)
    }

    blocked?.let { app ->
        LimitReachedDialog(app, opensToday[app.packageName] ?: 0, vm.usageToday(app.packageName), onDismiss = vm::dismissBlocked)
    }

    if (googleMissing) GoogleMissingDialog(onDismiss = vm::dismissGoogleMissing)

    editingGlance?.let { index ->
        GlanceCardDialog(
            index = index,
            current = settings.glanceCards[index],
            onPick = {
                vm.setGlanceCard(index, it)
                editingGlance = null
            },
            onDismiss = { editingGlance = null },
        )
    }

    if (accessibilityDisclosure) {
        AccessibilityDisclosureDialog(
            onAgree = {
                vm.dismissAccessibilityDisclosure()
                start(vm.accessibilityIntent())
            },
            onDismiss = vm::dismissAccessibilityDisclosure,
        )
    }
}
