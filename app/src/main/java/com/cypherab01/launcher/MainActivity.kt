package com.cypherab01.launcher

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import com.cypherab01.launcher.data.Slot
import com.cypherab01.launcher.data.SlotRow
import com.cypherab01.launcher.ui.SlotEditDialog
import com.cypherab01.launcher.ui.SlotIndexPicker
import com.cypherab01.launcher.ui.drawer.AppDrawer
import com.cypherab01.launcher.ui.drawer.AppOptionsDialog
import com.cypherab01.launcher.ui.gate.CodeGateScreen
import com.cypherab01.launcher.ui.home.HomeScreen
import com.cypherab01.launcher.ui.settings.PermissionActions
import com.cypherab01.launcher.ui.settings.SettingsScreen
import com.cypherab01.launcher.ui.theme.LaminarTheme
import com.cypherab01.launcher.ui.theme.LocalLaminarColors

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
            LaminarTheme { LauncherRoot(vm, resumeTick) }
        }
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
        // Home pressed while Laminar is already in front: return to the plain home screen.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            vm.onHomePressed()
        }
    }
}

@Composable
private fun LauncherRoot(vm: LauncherViewModel, resumeTick: Int) {
    val context = LocalContext.current
    val colors = LocalLaminarColors.current
    val overlay by vm.overlay.collectAsStateWithLifecycle()
    val gated by vm.gated.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val appsByKey by vm.appsByKey.collectAsStateWithLifecycle()
    val actionStates by vm.actionStates.collectAsStateWithLifecycle()

    var editingSlot by remember { mutableStateOf<Pair<SlotRow, Int>?>(null) }
    var appOptions by remember { mutableStateOf<AppEntry?>(null) }
    var pinning by remember { mutableStateOf<Pair<AppEntry, SlotRow>?>(null) }
    // Keep the last gated app so the code screen can animate out after it clears.
    var lastGated by remember { mutableStateOf<AppEntry?>(null) }
    if (gated != null) lastGated = gated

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

    BackHandler(enabled = gated != null || overlay != Overlay.NONE) {
        if (gated != null) vm.onGateDismissed() else vm.closeOverlay()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.scrimTop, colors.scrimBottom))),
    ) {
        HomeScreen(
            vm = vm,
            resumeTick = resumeTick,
            onEditSlot = { row, i -> editingSlot = row to i },
            onRequestCalendar = requestCalendar,
            onRequestLocation = requestLocation,
            onOpenUsageAccess = { start(vm.usageAccessIntent()) },
        )

        AnimatedVisibility(
            visible = overlay == Overlay.DRAWER,
            enter = slideInVertically { it / 3 } + fadeIn(),
            exit = slideOutVertically { it / 3 } + fadeOut(),
        ) {
            AppDrawer(
                apps = apps,
                autoKeyboard = settings.autoKeyboard,
                onLaunch = vm::launch,
                onLongPress = { appOptions = it },
                onClose = vm::closeOverlay,
            )
        }

        AnimatedVisibility(visible = overlay == Overlay.SETTINGS, enter = fadeIn(), exit = fadeOut()) {
            SettingsScreen(
                settings = settings,
                permissions = permissions,
                apps = apps,
                actions = PermissionActions(
                    defaultHome = { start(vm.defaultHomeIntent()) },
                    usageAccess = { start(vm.usageAccessIntent()) },
                    calendar = requestCalendar,
                    location = requestLocation,
                    notificationAccess = { start(vm.notificationAccessIntent()) },
                    accessibility = { start(vm.accessibilityIntent()) },
                    writeSettings = { start(vm.writeSettingsIntent()) },
                ),
                onSetClock = vm::setClock,
                onSetAutoKeyboard = vm::setAutoKeyboard,
                onUngate = { vm.setGated(it, false) },
                onClose = vm::closeOverlay,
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
    }

    editingSlot?.let { (row, index) ->
        SlotEditDialog(
            title = if (row == SlotRow.DOCK) "Dock slot ${index + 1}" else "Action slot ${index + 1}",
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
            title = if (row == SlotRow.DOCK) "Put ${app.label} in dock" else "Put ${app.label} in actions row",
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
