package com.cypherab01.laminar

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.app.Activity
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
import com.cypherab01.laminar.data.BackgroundStyle
import com.cypherab01.laminar.data.Slot
import com.cypherab01.laminar.data.MAX_DOCK
import com.cypherab01.laminar.data.QuickAction
import com.cypherab01.laminar.data.Zone
import com.cypherab01.laminar.ui.AccessibilityDisclosureDialog
import com.cypherab01.laminar.ui.ActionOptionsDialog
import com.cypherab01.laminar.ui.AppOptionsDialog
import com.cypherab01.laminar.ui.GlanceCardDialog
import com.cypherab01.laminar.ui.gate.CodeGateScreen
import com.cypherab01.laminar.ui.home.AppDragState
import com.cypherab01.laminar.ui.home.DraggedIcon
import com.cypherab01.laminar.ui.home.Drop
import com.cypherab01.laminar.ui.home.applyDrop
import com.cypherab01.laminar.ui.home.HomeScreen
import com.cypherab01.laminar.ui.home.RemoveZone
import com.cypherab01.laminar.ui.search.SearchOverlay
import com.cypherab01.laminar.ui.search.SearchReveal
import com.cypherab01.laminar.ui.settings.SettingsCallbacks
import com.cypherab01.laminar.ui.settings.SettingsScreen
import com.cypherab01.laminar.ui.setup.OnboardingScreen
import com.cypherab01.laminar.ui.setup.PermissionActions
import com.cypherab01.laminar.ui.theme.LaminarTheme
import com.cypherab01.laminar.ui.theme.LocalLaminarColors
import com.cypherab01.laminar.ui.theme.MeshBackground
import com.cypherab01.laminar.ui.theme.palette

class MainActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            LaminarTheme {
                // Over a raw system wallpaper, overlays need a heavier scrim (blur may be unavailable).
                val settings by vm.settings.collectAsStateWithLifecycle()
                val base = LocalLaminarColors.current
                val colors = if (settings.background == BackgroundStyle.SYSTEM) {
                    base.copy(overlayScrim = base.overlayScrim.copy(alpha = 0.6f))
                } else {
                    base
                }
                CompositionLocalProvider(LocalLaminarColors provides colors) {
                    LauncherRoot(vm, resumeTick, ::setWallpaperBlur, ::setShowWallpaper)
                }
            }
        }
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
        vm.mediaRepo.start()
        vm.deviceStatusRepo.start()
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        vm.refresh()
        // Notification access may have just been granted in Settings.
        vm.mediaRepo.start()
    }

    override fun onStop() {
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

/** A role-dialog result faster than this means the system refused to show it (declined twice before). */
private const val HOME_DIALOG_AUTO_DENY_MS = 600L

@Composable
private fun LauncherRoot(
    vm: LauncherViewModel,
    resumeTick: Int,
    setBlur: (Int) -> Unit,
    setShowWallpaper: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalLaminarColors.current
    val overlay by vm.overlay.collectAsStateWithLifecycle()
    val gated by vm.gated.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val appsByKey by vm.appsByKey.collectAsStateWithLifecycle()
    val actionStates by vm.actionStates.collectAsStateWithLifecycle()
    val usageByPackage by vm.usageByPackage.collectAsStateWithLifecycle()
    val accessibilityDisclosure by vm.accessibilityDisclosure.collectAsStateWithLifecycle()

    val azRows by vm.azRows.collectAsStateWithLifecycle()
    val drag = remember { AppDragState() }
    val reveal = remember { SearchReveal() }
    val onDrop: (Drop?) -> Unit = remember {
        { drop ->
            drop?.let(vm::applyDrop)
            // A drag out of search always ends on the home page.
            if (vm.overlay.value == Overlay.SEARCH) vm.closeOverlay()
        }
    }

    var actionOptions by remember { mutableStateOf<Pair<Slot.Action, Zone>?>(null) }
    var editingGlance by remember { mutableStateOf<Int?>(null) }
    var appOptions by remember { mutableStateOf<AppEntry?>(null) }
    // Keep the last gated app so the code screen can animate out after it clears.
    var lastGated by remember { mutableStateOf<AppEntry?>(null) }
    if (gated != null) lastGated = gated

    val dark = colors.isDark
    val mesh = settings.background.palette(dark)
    val useWallpaper = mesh == null
    LaunchedEffect(useWallpaper) { setShowWallpaper(useWallpaper) }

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
            onEditGlance = { editingGlance = it },
            onItemMenu = { item, zone ->
                when (item) {
                    is Slot.App -> appsByKey[item.key]?.let { appOptions = it }
                    is Slot.Action -> actionOptions = item to zone
                    Slot.Empty -> Unit
                }
            },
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
            apps = apps,
            azRows = azRows,
            usageMs = usageByPackage,
            drag = drag,
            onLaunch = vm::launch,
            onMenu = { appOptions = it },
            onDrop = onDrop,
            onWebSearch = vm::webSearch,
            onClose = vm::closeOverlay,
        )

        AnimatedVisibility(visible = overlay == Overlay.SETTINGS, enter = fadeIn(), exit = fadeOut()) {
            SettingsScreen(
                settings = settings,
                permissions = permissions,
                apps = apps,
                actions = permissionActions,
                callbacks = SettingsCallbacks(
                    onSetClock = vm::setClock,
                    onSetAction = { action, on ->
                        val item = Slot.Action(action)
                        if (on) vm.add(Zone.HOME, item) else { vm.remove(Zone.HOME, item); vm.remove(Zone.DOCK, item) }
                    },
                    onSetWidget = vm::setWidgetVisible,
                    onSetBackground = vm::setBackground,
                    onEditGlance = { editingGlance = it },
                    onSetTodayRows = vm::setTodayRows,
                    onSetCalendar = vm::setCalendar,
                    onSetShowLabels = vm::setShowLabels,
                    onSetHomeColumns = { vm.setHomeColumns(it) },
                    onUngate = { vm.setGated(it, false) },
                    onRunSetup = {
                        vm.closeOverlay()
                        vm.setOnboarded(false)
                    },
                    onClose = vm::closeOverlay,
                ),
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
                onFinish = { vm.setOnboarded(true) },
            )
        }

        RemoveZone(drag)
        DraggedIcon(drag)
    }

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

    appOptions?.let { app ->
        val item = Slot.App(app.key)
        val onHome = item in settings.homeItems
        val inDock = item in settings.dock
        AppOptionsDialog(
            app = app,
            onHome = onHome,
            inDock = inDock,
            dockFull = settings.dock.size >= MAX_DOCK,
            onToggleHome = {
                if (onHome) vm.remove(Zone.HOME, item) else vm.add(Zone.HOME, item)
                appOptions = null
            },
            onToggleDock = {
                if (inDock) vm.remove(Zone.DOCK, item) else vm.add(Zone.DOCK, item)
                appOptions = null
            },
            gated = app.packageName in settings.gatedPackages,
            onToggleGate = { vm.setGated(app.packageName, it) },
            onAppInfo = { vm.appInfo(app); appOptions = null },
            onUninstall = { vm.uninstall(app); appOptions = null },
            onDismiss = { appOptions = null },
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

    actionOptions?.let { (action, zone) ->
        ActionOptionsDialog(
            action = action.action,
            onRemove = {
                vm.remove(zone, action)
                actionOptions = null
            },
            onDismiss = { actionOptions = null },
        )
    }
}
