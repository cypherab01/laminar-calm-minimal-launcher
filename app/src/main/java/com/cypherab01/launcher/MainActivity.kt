package com.cypherab01.launcher

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cypherab01.launcher.data.AppEntry
import com.cypherab01.launcher.data.BackgroundStyle
import com.cypherab01.launcher.data.Slot
import com.cypherab01.launcher.data.SlotRow
import com.cypherab01.launcher.ui.AppOptionsDialog
import com.cypherab01.launcher.ui.SlotEditDialog
import com.cypherab01.launcher.ui.SlotIndexPicker
import com.cypherab01.launcher.ui.gate.CodeGateScreen
import com.cypherab01.launcher.ui.home.HomeScreen
import com.cypherab01.launcher.ui.search.SearchOverlay
import com.cypherab01.launcher.ui.settings.SettingsCallbacks
import com.cypherab01.launcher.ui.settings.SettingsScreen
import com.cypherab01.launcher.ui.setup.OnboardingScreen
import com.cypherab01.launcher.ui.setup.PermissionActions
import com.cypherab01.launcher.ui.theme.LaminarTheme
import com.cypherab01.launcher.ui.theme.LocalLaminarColors
import com.cypherab01.launcher.ui.theme.MeshBackground
import com.cypherab01.launcher.ui.theme.palette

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

    var editingSlot by remember { mutableStateOf<Pair<SlotRow, Int>?>(null) }
    var appOptions by remember { mutableStateOf<AppEntry?>(null) }
    var pinning by remember { mutableStateOf<Pair<AppEntry, SlotRow>?>(null) }
    // Keep the last gated app so the code screen can animate out after it clears.
    var lastGated by remember { mutableStateOf<AppEntry?>(null) }
    if (gated != null) lastGated = gated

    val dark = colors.isDark
    val mesh = settings.background.palette(dark)
    val useWallpaper = mesh == null
    LaunchedEffect(useWallpaper) { setShowWallpaper(useWallpaper) }

    // Animate the wallpaper blur in/out with the overlays (radius changes are cheap on 12+).
    // Only meaningful with the system wallpaper; built-in backgrounds are already soft.
    val blurred = useWallpaper && (overlay != Overlay.NONE || !settings.onboarded)
    val blur = remember { Animatable(0f) }
    LaunchedEffect(blurred) {
        blur.animateTo(if (blurred) BLUR_RADIUS_PX.toFloat() else 0f, tween(220)) {
            setBlur(value.toInt())
        }
    }

    fun start(intent: Intent) {
        runCatching { context.startActivity(intent) }
    }

    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refresh() }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.refresh()
        vm.refreshWeather(force = true)
    }
    val requestCalendar = { calendarPermission.launch(Manifest.permission.READ_CALENDAR) }
    val requestLocation = { locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
    val permissionActions = remember {
        PermissionActions(
            defaultHome = { start(vm.defaultHomeIntent()) },
            usageAccess = { start(vm.usageAccessIntent()) },
            calendar = requestCalendar,
            location = requestLocation,
            notificationAccess = { start(vm.notificationAccessIntent()) },
            accessibility = { start(vm.accessibilityIntent()) },
            writeSettings = { start(vm.writeSettingsIntent()) },
        )
    }

    BackHandler(enabled = gated != null || overlay != Overlay.NONE) {
        if (gated != null) vm.onGateDismissed() else vm.closeOverlay()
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
            onEditSlot = { row, i -> editingSlot = row to i },
            onAppLongPress = { appOptions = it },
            onRequestCalendar = requestCalendar,
            onRequestLocation = requestLocation,
            onOpenUsageAccess = { start(vm.usageAccessIntent()) },
        )

        AnimatedVisibility(
            visible = overlay == Overlay.SEARCH,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            SearchOverlay(
                apps = apps,
                usageMs = usageByPackage,
                onLaunch = vm::launch,
                onLongPress = { appOptions = it },
                onWebSearch = vm::webSearch,
                onClose = vm::closeOverlay,
            )
        }

        AnimatedVisibility(visible = overlay == Overlay.SETTINGS, enter = fadeIn(), exit = fadeOut()) {
            SettingsScreen(
                settings = settings,
                permissions = permissions,
                apps = apps,
                appsByKey = appsByKey,
                actionStates = actionStates,
                actions = permissionActions,
                callbacks = SettingsCallbacks(
                    onSetClock = vm::setClock,
                    onSetCount = vm::setCount,
                    onSwap = vm::swapSlots,
                    onEditSlot = { row, i -> editingSlot = row to i },
                    onSetWidget = vm::setWidgetVisible,
                    onSetBackground = vm::setBackground,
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
    }

    editingSlot?.let { (row, index) ->
        SlotEditDialog(
            title = if (row == SlotRow.DOCK) "Essential app ${index + 1}" else "Widget button ${index + 1}",
            apps = apps,
            onSet = { slot: Slot ->
                vm.setSlot(row, index, slot)
                editingSlot = null
            },
            onDismiss = { editingSlot = null },
        )
    }

    appOptions?.let { app ->
        AppOptionsDialog(
            app = app,
            gated = app.packageName in settings.gatedPackages,
            onPinToDock = { pinning = app to SlotRow.DOCK; appOptions = null },
            onPinToActions = { pinning = app to SlotRow.ACTIONS; appOptions = null },
            onToggleGate = { vm.setGated(app.packageName, it) },
            onAppInfo = { vm.appInfo(app); appOptions = null },
            onUninstall = { vm.uninstall(app); appOptions = null },
            onDismiss = { appOptions = null },
        )
    }

    pinning?.let { (app, row) ->
        SlotIndexPicker(
            title = if (row == SlotRow.DOCK) "Add to essential apps" else "Add to widget row",
            slots = settings.row(row),
            appsByKey = appsByKey,
            states = actionStates,
            onPick = { i ->
                vm.setSlot(row, i, Slot.App(app.key))
                pinning = null
            },
            onDismiss = { pinning = null },
        )
    }
}
