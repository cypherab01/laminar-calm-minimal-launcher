package com.cypherab01.laminar.ui.home

import android.os.Build
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode

import android.text.format.DateFormat
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.DisposableEffect
import com.cypherab01.laminar.data.MAX_DOCK
import com.cypherab01.laminar.data.MAX_HOME_ROWS
import com.cypherab01.laminar.data.homeCell
import com.cypherab01.laminar.data.Zone
import com.cypherab01.laminar.ui.ItemIcon
import com.cypherab01.laminar.ui.dockIconSize
import com.cypherab01.laminar.ui.label
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LastBaseline
import java.time.LocalDate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryFull
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.runtime.rememberCoroutineScope
import com.cypherab01.laminar.ui.search.RevealDistance
import com.cypherab01.laminar.ui.search.SearchReveal
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cypherab01.laminar.LauncherViewModel
import com.cypherab01.laminar.Overlay
import com.cypherab01.laminar.data.AppEntry
import com.cypherab01.laminar.data.AppKey
import com.cypherab01.laminar.data.CalendarEvent
import com.cypherab01.laminar.data.CalendarState
import com.cypherab01.laminar.data.CalendarSystem
import com.cypherab01.laminar.data.GlanceCard
import com.cypherab01.laminar.data.HomeWidget
import com.cypherab01.laminar.data.LauncherSettings
import com.cypherab01.laminar.data.Slot
import com.cypherab01.laminar.data.UsageSummary
import com.cypherab01.laminar.data.WeatherState
import com.cypherab01.laminar.system.ActionStates
import com.cypherab01.laminar.system.DeviceStatus
import com.cypherab01.laminar.system.GoogleSearch
import com.cypherab01.laminar.system.GoogleWidget
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.key
import com.cypherab01.laminar.system.LaunchOrigin
import com.cypherab01.laminar.system.MediaInfo
import com.cypherab01.laminar.ui.AppIcon
import com.cypherab01.laminar.ui.theme.LocalLaminarColors
import com.cypherab01.laminar.ui.theme.Motion
import com.cypherab01.laminar.ui.theme.Radii
import com.cypherab01.laminar.ui.theme.Inter
import com.cypherab01.laminar.ui.theme.TABULAR
import com.cypherab01.laminar.ui.theme.TabularStyle
import com.cypherab01.laminar.ui.theme.glass
import com.cypherab01.laminar.ui.theme.glassInset
import com.cypherab01.laminar.ui.theme.pressable
import com.cypherab01.laminar.ui.weatherIcon
import com.cypherab01.laminar.ui.weatherLabel
import com.cypherab01.laminar.util.Format
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * The single home page, top to bottom: three glance cards, Today, media (while playing), the
 * user's pinned home apps (bottom-aligned, near the thumb), the optional Google search bar and the dock.
 * Every other app is one swipe up away in search.
 */
@Composable
fun HomeScreen(
    vm: LauncherViewModel,
    resumeTick: Int,
    transitions: HomeTransitions,
    onEditGlance: (Int) -> Unit,
    drag: AppDragState,
    reveal: SearchReveal,
    onDrop: (Drop?) -> Unit,
    onRequestCalendar: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenUsageAccess: () -> Unit,
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val appsByKey by vm.appsByKey.collectAsStateWithLifecycle()
    val states by vm.actionStates.collectAsStateWithLifecycle()
    val usage by vm.usage.collectAsStateWithLifecycle()
    val calendar by vm.calendar.collectAsStateWithLifecycle()
    val weather by vm.weather.collectAsStateWithLifecycle()
    val media by vm.media.collectAsStateWithLifecycle()
    val device by vm.deviceStatus.collectAsStateWithLifecycle()
    val overlay by vm.overlay.collectAsStateWithLifecycle()
    val now = rememberMinuteClock(resumeTick)
    // New day while home stays on screen: screen time, longest break and Today reset at midnight.
    val day = remember(now) { LocalDate.now().toEpochDay() }
    val firstDay = remember { day }
    LaunchedEffect(day) { if (day != firstDay) vm.refresh() }

    val threshold = with(LocalDensity.current) { 56.dp.toPx() }
    val scope = rememberCoroutineScope()

    // Home recedes (fade + scale down) under any overlay so translucent layers never stack,
    // and settles back with a spring. Only graphicsLayer values animate: nothing recomposes.
    // Search is the exception: home follows the finger-driven reveal progress instead, except
    // while an app is dragged out of search (home must show so it can be dropped here).
    val shown = (overlay == Overlay.NONE || overlay == Overlay.SEARCH || drag.active) && settings.onboarded
    val presence = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(shown) { presence.animateTo(if (shown) 1f else 0f, Motion.smooth) }
    val dragShow = remember { Animatable(0f) }
    LaunchedEffect(drag.active) { dragShow.animateTo(if (drag.active) 1f else 0f, Motion.smooth) }

    // Double-tap to lock: home sinks back first, then the screen goes off (a system animation).
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lockWithMotion: () -> Unit = {
        scope.launch {
            transitions.animateLeave(HomeMotion.LOCK)
            val locking = vm.lockScreen()
            // Not locked (no accessibility access yet), or the screen somehow stayed on: come back.
            if (locking) delay(LOCK_FAILSAFE_MS)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                transitions.animateEnter(HomeMotion.APP, fromHidden = false)
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                // How far search is pulled in (ignored while an app is dragged out of search).
                val r = reveal.progress.value * (1f - dragShow.value)
                val p = presence.value * (1f - r)
                alpha = p
                val s = 0.94f + 0.06f * p
                scaleX = s
                scaleY = s
                // Opening / returning from an app, unlocking, double-tap lock (HomeTransitions).
                transitions.applyTo(this)
                // Pixel-style: home blurs a little more the further search is pulled (Android 12+).
                // GPU RenderEffect on this layer only; none at rest, so the idle home costs nothing.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val radius = HomeBlur.toPx() * r
                    renderEffect = if (radius >= 0.5f) BlurEffect(radius, radius, TileMode.Decal) else null
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { lockWithMotion() },
                )
            }
            .pointerInput(Unit) {
                val distance = RevealDistance.toPx()
                val tracker = VelocityTracker()
                var total = 0f
                var mode = SwipeMode.NONE
                fun release(velocityY: Float) {
                    if (mode == SwipeMode.SEARCH) {
                        reveal.settle(scope, -velocityY / distance, isOpen = false, open = vm::openSearch, close = {})
                    }
                    mode = SwipeMode.NONE
                }
                // Swipe up pulls search in with the finger (keyboard past halfway); moving back
                // down, still holding, takes it away again. Release decides (position + fling).
                // Swipe down opens the notification shade once it passes the threshold.
                detectVerticalDragGestures(
                    onDragStart = { total = 0f; mode = SwipeMode.NONE; tracker.resetTracking() },
                    onDragEnd = { release(tracker.calculateVelocity().y) },
                    onDragCancel = { release(0f) },
                    onVerticalDrag = { change, delta ->
                        tracker.addPointerInputChange(change)
                        total += delta
                        change.consume()
                        if (mode == SwipeMode.NONE) {
                            mode = if (delta < 0) SwipeMode.SEARCH else SwipeMode.SHADE
                        }
                        when (mode) {
                            SwipeMode.SEARCH -> reveal.dragTo(scope, -total / distance)
                            SwipeMode.SHADE -> if (total > threshold) {
                                mode = SwipeMode.DONE
                                vm.expandNotifications()
                            }
                            else -> Unit
                        }
                    },
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        if (settings.shows(HomeWidget.DATE)) {
            // The drag targets (Remove / App info / Uninstall) sit over the date: fade it out under them.
            val dateAlpha by animateFloatAsState(if (drag.actions.isEmpty()) 1f else 0f, Motion.smooth, label = "dateFade")
            Box(Modifier.graphicsLayer { alpha = dateAlpha }) { DateHeader(now, settings.calendar, settings.showOtherDate) }
            Spacer(Modifier.height(14.dp))
        } else {
            Spacer(Modifier.height(4.dp))
        }
        if (settings.shows(HomeWidget.GLANCE)) {
            GlanceRow(
                settings = settings,
                now = now,
                weather = weather,
                usage = usage,
                device = device,
                onClick = { card ->
                    when (card) {
                        // Only tappable while location is missing (then it asks for it).
                        GlanceCard.WEATHER -> onRequestLocation()
                        GlanceCard.WORLD_CLOCK -> Unit // informational only
                        // Only tappable while usage access is missing (then it asks for it).
                        GlanceCard.SCREEN_TIME, GlanceCard.LONGEST_BREAK, GlanceCard.UNLOCKS -> onOpenUsageAccess()
                        GlanceCard.NEXT_ALARM -> vm.openAlarms()
                        GlanceCard.BATTERY -> vm.openBattery()
                    }
                },
                onLongPress = onEditGlance,
            )
            Spacer(Modifier.height(12.dp))
        }
        val visibleHome = remember(settings.homeCells, appsByKey) { settings.homeCells.filterValues { it.isShown(appsByKey) } }
        val visibleDock = remember(settings.dock, appsByKey) { settings.dock.filter { it.isShown(appsByKey) } }
        // Rows the grid must keep so no placed app is ever pushed out of view.
        val neededRows = remember(settings.homeCells, settings.homeColumns) {
            (settings.homeCells.keys.maxOrNull()?.let { it / settings.homeColumns + 1 } ?: 0).coerceAtMost(MAX_HOME_ROWS)
        }
        val playing = media
        HomeMiddle(
            gridMinHeight = minCellHeight(settings.showLabels) * neededRows,
            today = {
                val hasEvents = (calendar as? CalendarState.Events)?.events?.isNotEmpty() == true
                AnimatedVisibility(
                    visible = settings.shows(HomeWidget.TODAY) && (!settings.todayOnlyWithEvents || hasEvents),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    TodayCard(
                        state = calendar,
                        now = now,
                        rows = settings.todayRows,
                        onRequestPermission = onRequestCalendar,
                        onOpenCalendar = vm::openCalendar,
                        onOpenEvent = vm::openEvent,
                    )
                }
            },
            media = {
                AnimatedVisibility(
                    visible = settings.shows(HomeWidget.MEDIA) && playing != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val m = playing ?: return@AnimatedVisibility
                    MediaCard(m, onOpen = vm.mediaRepo::openPlayer, onPrev = { vm.mediaRepo.previous() },
                        onPlayPause = vm.mediaRepo::playPause, onNext = { vm.mediaRepo.next() })
                }
            },
            grid = {
                HomeGrid(
                    cells = visibleHome,
                    appsByKey = appsByKey,
                    states = states,
                    showHint = settings.onboarded,
                    showLabels = settings.showLabels,
                    columns = settings.homeColumns,
                    drag = drag,
                    onTap = vm::launchSlot,
                    onDrop = onDrop,
                    modifier = Modifier.fillMaxSize(),
                )
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        if (settings.googleSearchBar) {
            val google = remember(appsByKey) {
                appsByKey.values.firstOrNull { it.packageName == GoogleSearch.PACKAGE && !it.isWorkProfile }
            }
            // Null when plain is chosen, or the widget went away with the Google app.
            val widget = remember(settings.googleWidgetId, appsByKey) {
                settings.googleWidgetId.takeIf { it != 0 }?.let(vm.googleWidget::info)
            }
            if (widget != null) {
                GoogleWidgetBar(vm.googleWidget, settings.googleWidgetId, widget)
            } else {
                GoogleSearchBar(google, onClick = vm::openGoogleSearch)
            }
            Spacer(Modifier.height(12.dp))
        }
        Dock(visibleDock, appsByKey, states, drag, onTap = vm::launchSlot, onDrop = onDrop)
    }
}

/**
 * Today card, media card and the app grid share the free space. The grid always gets at least
 * [gridMinHeight] (enough rows for every placed app); the Today card is measured with what's
 * left and shrinks (its events scroll) rather than ever pushing an app out of view.
 * The gap under the Today card is part of this layout, not of the card, so squeezing the card
 * never eats the gap (the cards would touch).
 */
@Composable
private fun HomeMiddle(
    gridMinHeight: Dp,
    today: @Composable () -> Unit,
    media: @Composable () -> Unit,
    grid: @Composable () -> Unit,
    modifier: Modifier,
) {
    Layout(contents = listOf(today, media, grid), modifier = modifier) { (todayM, mediaM, gridM), constraints ->
        val width = constraints.maxWidth
        val total = constraints.maxHeight
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val mediaP = mediaM.map { it.measure(loose) }
        val mediaH = mediaP.sumOf { it.height }
        val gap = SectionGap.roundToPx()
        val todayMax = (total - mediaH - gap - gridMinHeight.roundToPx()).coerceAtLeast(TodayMinHeight.roundToPx())
        val todayP = todayM.map { it.measure(loose.copy(maxHeight = todayMax)) }
        val todayCardH = todayP.sumOf { it.height }
        val todayH = if (todayCardH > 0) todayCardH + gap else 0
        val gridH = (total - mediaH - todayH).coerceAtLeast(0)
        val gridP = gridM.map { it.measure(Constraints.fixed(width, gridH)) }
        layout(width, total) {
            var y = 0
            todayP.forEach { it.place(0, y); y += it.height }
            if (todayCardH > 0) y += gap
            mediaP.forEach { it.place(0, y); y += it.height }
            gridP.forEach { it.place(0, y) }
        }
    }
}

/** Header + one event row + padding: the Today card never gets smaller than this. */
private val TodayMinHeight = 112.dp
/** Space under the Today card (above the media card or the app grid). */
private val SectionGap = 12.dp
/** After double-tap lock, home comes back if the screen is still on this long. */
private const val LOCK_FAILSAFE_MS = 1500L

/** Apps that were uninstalled (or aren't loaded yet) are skipped. */
private fun Slot.isShown(appsByKey: Map<AppKey, AppEntry>) = when (this) {
    is Slot.App -> key in appsByKey
    is Slot.Action -> true
    Slot.Empty -> false
}

private fun Slot.dragItem(appsByKey: Map<AppKey, AppEntry>, zone: Zone) =
    DragItem(this, (this as? Slot.App)?.let { appsByKey[it.key] }, DragSource.Placed(zone))

// --- Home grid --------------------------------------------------------------------------------

/**
 * Smallest a home row may get; rows then stretch to fill the free space exactly. With labels an
 * item is icon + label (~75dp), so rows get extra room to keep a clear gap between them.
 */
private fun minCellHeight(showLabels: Boolean) = if (showLabels) 96.dp else 78.dp
/** Rows never grow taller than this, so a nearly empty home doesn't spread icons far apart. */
private fun maxCellHeight(showLabels: Boolean) = if (showLabels) 116.dp else 104.dp
/** Icon size per apps-per-row: smaller icons in denser rows so 7 still fit a 360dp-wide phone. */
private fun itemSize(columns: Int) = when (columns) {
    4 -> 54.dp
    5 -> 50.dp
    6 -> 46.dp
    else -> 42.dp
}

/**
 * The home grid, Pixel-style: [columns] (4–7, Settings) × the rows that fit, anchored to the bottom (near the
 * thumb). Every cell is a real position: an item can sit in any cell and empty cells stay empty
 * (nothing is drawn), so filling row 1 isn't needed to use row 4.
 *
 * While something is dragged over it, a ghost shows the exact cell it will land in, and an item
 * it would push out is already shown (gliding, via animateItem) in the cell it will move to.
 */
@Composable
private fun HomeGrid(
    cells: Map<Int, Slot>,
    appsByKey: Map<AppKey, AppEntry>,
    states: ActionStates,
    showHint: Boolean,
    showLabels: Boolean,
    columns: Int,
    drag: AppDragState,
    onTap: (Slot) -> Unit,
    onDrop: (Drop?) -> Unit,
    modifier: Modifier,
) {
    val colors = LocalLaminarColors.current
    val density = LocalDensity.current
    var area by remember { mutableStateOf(Rect.Zero) }

    BoxWithConstraints(modifier.onGloballyPositioned { area = it.boundsInRoot() }) {
        // As many rows as fit at the minimum height, then share out the leftover so the grid uses
        // the entire free space (no dead strip above it).
        val minCell = minCellHeight(showLabels)
        val rows = minOf((maxHeight / minCell).toInt(), MAX_HOME_ROWS).coerceAtLeast(0)
        val cellHeight = if (rows == 0) minCell else minOf(maxHeight / rows, maxCellHeight(showLabels))
        val cellCount = rows * columns
        val itemSize = itemSize(columns)
        val cellPx = with(density) { cellHeight.toPx() }
        // Cells above the rows that fit this screen are kept but not shown.
        val shown = remember(cells, cellCount) { cells.filterKeys { it < cellCount } }

        SideEffect {
            drag.homeCellCount = cellCount
            drag.homeColumns = columns
            drag.indexAt[Zone.HOME] = { root, slot -> homeCellAt(root, area, rows, columns, cellPx, shown, slot) }
        }
        DisposableEffect(Unit) { onDispose { drag.indexAt.remove(Zone.HOME) } }

        val layout = drag.previewHome(shown)
        if (layout.isEmpty() && showHint && !drag.active) {
            Text(
                "Swipe up, hold an app and drag it to any spot here",
                color = colors.faint,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
            )
        }
        // Top-to-bottom visual order; cell numbers count from the bottom row.
        val visual = remember(layout, rows, columns) {
            List(cellCount) { v -> layout[homeCell(rows - 1 - v / columns, v % columns, columns)] }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Bottom,
            userScrollEnabled = false,
        ) {
            items(cellCount, key = { v -> visual[v]?.encode() ?: "empty:$v" }) { v ->
                val slot = visual[v]
                if (slot == null) {
                    // Empty cell: nothing drawn, no gestures (home's own tap / long-press apply).
                    Spacer(Modifier.height(cellHeight))
                    return@items
                }
                val look = drag.look(Zone.HOME, slot)
                Column(
                    Modifier
                        .animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = spring(0.8f, 500f))
                        .height(cellHeight)
                        .dragSource(slot.dragItem(appsByKey, Zone.HOME), drag,
                            onTap = { onTap(slot) }, onDrop = onDrop),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    when (look) {
                        ItemLook.Gap -> Spacer(Modifier.size(itemSize))
                        else -> ItemIcon(slot, appsByKey, states, itemSize, ghost = look == ItemLook.Ghost)
                    }
                    // Hidden labels: the icon alone, centred in its cell (row heights don't change).
                    if (showLabels) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (look == ItemLook.Normal) slot.label(appsByKey) else "",
                            color = colors.content,
                            fontSize = if (columns >= 6) 11.sp else 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            style = wallpaperText(),
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

// --- Dock -------------------------------------------------------------------------------------

private val DockHeight = 80.dp

/** Google's own search widget above the dock. Google draws it and opens whatever is tapped. */
@Composable
private fun GoogleWidgetBar(host: GoogleWidget, id: Int, info: AppWidgetProviderInfo) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(GoogleWidgetHeight)) {
        val width = maxWidth.value.roundToInt()
        val height = GoogleWidgetHeight.value.roundToInt()
        key(id) {
            AndroidView(factory = { host.createView(it, id, info) }, modifier = Modifier.fillMaxSize())
            // The widget picks its layout (how many buttons) from the size it's told.
            LaunchedEffect(width) {
                host.setSize(id, width, height)
            }
        }
    }
}

private val GoogleWidgetHeight = 56.dp

/** Glass pill above the dock. Looks like a field but only opens the Google app, where the typing happens. */
@Composable
private fun GoogleSearchBar(google: AppEntry?, onClick: () -> Unit) {
    val colors = LocalLaminarColors.current
    val view = LocalView.current
    val bounds = remember { arrayOf(Rect.Zero) }
    Row(
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned { bounds[0] = it.boundsInWindow() }
            .pressable {
                LaunchOrigin.record(view, bounds[0])
                onClick()
            }
            .glass(colors, Radii.pill)
            .height(52.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (google != null) {
            Image(google.icon, null, Modifier.size(26.dp))
        } else {
            Icon(Icons.Outlined.Search, null, tint = colors.muted, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text("Search Google", color = colors.muted, fontSize = 16.sp, maxLines = 1)
    }
}

/** Up to [MAX_DOCK] items spread evenly on a glass bar; drops shift the others aside. */
@Composable
private fun Dock(
    items: List<Slot>,
    appsByKey: Map<AppKey, AppEntry>,
    states: ActionStates,
    drag: AppDragState,
    onTap: (Slot) -> Unit,
    onDrop: (Drop?) -> Unit,
) {
    val colors = LocalLaminarColors.current
    val reach = with(LocalDensity.current) { 28.dp.toPx() }
    var area by remember { mutableStateOf(Rect.Zero) }
    SideEffect {
        drag.indexAt[Zone.DOCK] = { root, slot ->
            // The dragged icon floats above the finger, so accept a little above the bar too.
            val hit = Rect(area.left, area.top - reach, area.right, area.bottom)
            gridIndexAt(root, hit, items, slot, MAX_DOCK, MAX_DOCK, hit.height, spread = true)
        }
    }
    DisposableEffect(Unit) { onDispose { drag.indexAt.remove(Zone.DOCK) } }

    val displayed = drag.previewDock(items)
    val size = dockIconSize(displayed.size)
    Box(
        Modifier
            .fillMaxWidth()
            .height(DockHeight)
            .glass(colors, Radii.dock)
            .onGloballyPositioned { area = it.boundsInRoot() },
        contentAlignment = Alignment.Center,
    ) {
        if (displayed.isEmpty()) {
            Text("Drag apps here", color = colors.faint, fontSize = 13.sp)
        }
        LazyRow(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            userScrollEnabled = false,
        ) {
            items(displayed, key = { it.encode() }) { slot ->
                val look = drag.look(Zone.DOCK, slot)
                Box(
                    Modifier
                        .animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = spring(0.8f, 500f))
                        .dragSource(slot.dragItem(appsByKey, Zone.DOCK), drag,
                            onTap = { onTap(slot) }, onDrop = onDrop),
                ) {
                    when (look) {
                        ItemLook.Gap -> Spacer(Modifier.size(size))
                        else -> ItemIcon(slot, appsByKey, states, size, ghost = look == ItemLook.Ghost)
                    }
                }
            }
        }
    }
}

// --- Date -------------------------------------------------------------------------------------

/**
 * Date header, spanning the full width so it lines up with the cards below:
 * a small weekday label over the date ("8 December", or "22 Mangsir" in BS), with the year
 * on the right ("2026", or "2083 BS"). The date is the one emphasized element.
 */
@Composable
private fun DateHeader(now: Long, calendar: CalendarSystem, showOther: Boolean) {
    val colors = LocalLaminarColors.current
    val date = remember(now / 60_000) { java.time.Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate() }
    val parts = remember(date, calendar) { Format.dateParts(date, bs = calendar == CalendarSystem.BS) }
    // The other calendar's full date (`17 December 2026` / `2 Poush 2083 BS`). None when BS fell back
    // to AD (outside the BS table), so the same date never shows twice.
    val other = remember(date, calendar, showOther) {
        if (!showOther) null
        else Format.dateParts(date, bs = !parts.isBs).takeIf { it.isBs != parts.isBs }?.full()
    }
    val style = wallpaperText().merge(TabularStyle)
    // Weekday, then the date with its year inline (small and faint: rarely needed), the other
    // calendar's date small at the right of that line. "BS" only when nothing else says which calendar.
    val year = if (parts.isBs && other == null) "${parts.year} BS" else parts.year
    val dateLine = remember(parts, year, colors.faint) {
        buildAnnotatedString {
            append("${parts.day} ${parts.month}")
            withStyle(SpanStyle(fontSize = 16.sp, color = colors.faint, letterSpacing = 0.sp)) { append("  $year") }
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text(parts.weekday.uppercase(), color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp, style = style)
        // The big date is measured first and never squeezed; on a narrow phone the small date gives way (…).
        Row {
            Text(
                dateLine,
                color = colors.content, fontSize = 28.sp, fontWeight = FontWeight.Medium,
                letterSpacing = (-0.4).sp, maxLines = 1, style = style,
                modifier = Modifier.alignBy(LastBaseline),
            )
            if (other != null) {
                Text(other, color = colors.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, style = style,
                    modifier = Modifier.weight(1f).padding(start = 12.dp).alignBy(LastBaseline))
            }
        }
    }
}

private fun Format.DateParts.full() = if (isBs) "$day $month $year BS" else "$day $month $year"

private enum class SwipeMode { NONE, SEARCH, SHADE, DONE }

/** Home's blur radius with search fully pulled in (scaled by reveal progress). */
private val HomeBlur = 14.dp

/** Current time, re-emitted on each minute boundary and whenever the launcher resumes. */
@Composable
private fun rememberMinuteClock(resumeTick: Int): Long {
    val now by produceState(System.currentTimeMillis(), resumeTick) {
        while (true) {
            value = System.currentTimeMillis()
            delay(60_000 - value % 60_000 + 50)
        }
    }
    return now
}

/** Soft shadow so text stays legible on bright wallpapers. */
@Composable
private fun wallpaperText(): TextStyle {
    val colors = LocalLaminarColors.current
    // Explicit styles replace the theme's, so this carries the font family too.
    return if (colors.isDark) TextStyle(fontFamily = Inter, shadow = Shadow(Color(0x66000000), Offset(0f, 1f), 8f))
    else TextStyle(fontFamily = Inter)
}

// --- Glance cards -----------------------------------------------------------------------------

private data class Glance(
    val label: String,
    val icon: ImageVector,
    val value: String,
    val caption: String,
    /** 0–1 for a thin meter under the value (battery), or null. */
    val meter: Float? = null,
)

@Composable
private fun GlanceRow(
    settings: LauncherSettings,
    now: Long,
    weather: WeatherState,
    usage: UsageSummary?,
    device: DeviceStatus,
    onClick: (GlanceCard) -> Unit,
    onLongPress: (Int) -> Unit,
) {
    val is24h = DateFormat.is24HourFormat(LocalContext.current)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        settings.glanceCards.forEachIndexed { i, card ->
            val glance = glanceFor(card, settings, now, weather, usage, device, is24h)
            GlanceTile(
                glance = glance,
                clickable = card.isTappable(usage != null, weather !is WeatherState.NoPermission),
                onClick = { onClick(card) },
                onLongPress = { onLongPress(i) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** World clock is informational; weather and usage cards only react while their permission is missing. */
private fun GlanceCard.isTappable(hasUsage: Boolean, hasLocation: Boolean) = when (this) {
    GlanceCard.WEATHER -> !hasLocation
    GlanceCard.WORLD_CLOCK -> false
    GlanceCard.SCREEN_TIME, GlanceCard.LONGEST_BREAK, GlanceCard.UNLOCKS -> !hasUsage
    GlanceCard.NEXT_ALARM, GlanceCard.BATTERY -> true
}

private fun glanceFor(
    card: GlanceCard,
    settings: LauncherSettings,
    now: Long,
    weather: WeatherState,
    usage: UsageSummary?,
    device: DeviceStatus,
    is24h: Boolean,
): Glance = when (card) {
    GlanceCard.WEATHER -> when (weather) {
        is WeatherState.Ready -> {
            val w = weather.weather
            val hiLo = if (w.highC != null && w.lowC != null) "H ${w.highC.roundToInt()}°  L ${w.lowC.roundToInt()}°" else "Now"
            Glance(weatherLabel(w.code), weatherIcon(w.code), "${w.temperatureC.roundToInt()}°", hiLo)
        }
        WeatherState.NoPermission -> Glance("Weather", Icons.Outlined.LocationOff, "—", "Tap to allow")
        WeatherState.Unavailable -> Glance("Weather", weatherIcon(-1), "—", "Updating")
    }
    GlanceCard.SCREEN_TIME -> Glance(
        "Screen time", Icons.Outlined.HourglassEmpty,
        usage?.screenTimeMs?.let(Format::duration) ?: "—",
        if (usage == null) "Tap to allow" else "",
    )
    GlanceCard.LONGEST_BREAK -> Glance(
        "Break", Icons.Outlined.Bedtime,
        usage?.longestBreakMs?.let(Format::duration) ?: "—",
        if (usage == null) "Tap to allow" else "longest today",
    )
    GlanceCard.UNLOCKS -> Glance(
        "Unlocks", Icons.Outlined.LockOpen,
        usage?.unlocks?.toString() ?: "—",
        if (usage == null) "Tap to allow" else "today",
    )
    GlanceCard.NEXT_ALARM -> {
        val alarm = device.nextAlarmMs
        if (alarm == null) {
            Glance("Alarm", Icons.Outlined.Alarm, "Off", "No alarm set")
        } else {
            Glance("Alarm", Icons.Outlined.Alarm, Format.clockShort(alarm, ZoneId.systemDefault(), is24h),
                Format.alarmCaption(alarm, now))
        }
    }
    GlanceCard.BATTERY -> {
        val pct = device.batteryPercent
        Glance(
            "Battery",
            if (device.charging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryFull,
            pct?.let { "$it%" } ?: "—",
            if (device.charging) "Charging" else "On battery",
            meter = pct?.let { it / 100f },
        )
    }
    GlanceCard.WORLD_CLOCK -> {
        val zone = runCatching { ZoneId.of(settings.clockZoneId) }.getOrDefault(ZoneId.systemDefault())
        Glance(settings.clockLabel, Icons.Outlined.Public, Format.clockShort(now, zone, is24h),
            Format.zoneDifference(zone, now))
    }
}

@Composable
private fun GlanceTile(
    glance: Glance,
    clickable: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier,
) {
    val colors = LocalLaminarColors.current
    // Informational tiles (weather, world clock) don't react to taps; hold still changes them.
    val interaction = if (clickable) {
        Modifier.pressable(onLongClick = onLongPress, onClick = onClick)
    } else {
        Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { onLongPress() }) }
    }
    Column(
        modifier
            .height(112.dp)
            .then(interaction)
            .glass(colors, Radii.tile)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        GlanceLabel(glance.label, glance.icon)
        Spacer(Modifier.weight(1f))
        FitText(bigDigits(glance.value), color = colors.content, maxSize = 30.sp)
        if (glance.meter != null) {
            Spacer(Modifier.height(5.dp))
            Meter(glance.meter)
            Spacer(Modifier.height(5.dp))
        } else {
            Spacer(Modifier.height(2.dp))
        }
        Text(glance.caption, color = colors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TabularStyle)
    }
}

/**
 * Icon + uppercase label that never gets cut ("SCREEN TIME", "KATHMANDU" on a narrow tile):
 * if it doesn't fit, it tightens step by step: drop the icon, tighten tracking, then shrink the type.
 * Only an extreme case (huge font scale) still ellipsizes.
 */
@Composable
private fun GlanceLabel(label: String, icon: ImageVector) {
    val colors = LocalLaminarColors.current
    val text = label.uppercase()
    var step by remember(text) { mutableIntStateOf(0) }
    var ready by remember(text) { mutableStateOf(false) }
    val showIcon = step == 0
    val spacing = if (step <= 1) 0.6.sp else 0.1.sp
    val size = when {
        step <= 2 -> 10.sp
        step == 3 -> 9.sp
        else -> 8.sp
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(16.dp).drawWithContent { if (ready) drawContent() },
    ) {
        if (showIcon) {
            Icon(icon, null, tint = colors.muted, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text, color = colors.muted, fontSize = size, fontWeight = FontWeight.SemiBold,
            letterSpacing = spacing, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                val cut = result.didOverflowWidth || result.isLineEllipsized(0)
                if (cut && step < 4) step++ else ready = true
            },
        )
    }
}

@Composable
private fun Meter(fraction: Float) {
    val colors = LocalLaminarColors.current
    Box(Modifier.fillMaxWidth().height(4.dp).glassInset(colors, Radii.pill)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0.04f, 1f))
                .fillMaxHeight()
                .background(if (fraction <= 0.15f) Color(0xFFFF453A) else colors.content, Radii.pill),
        )
    }
}

/** Digits at full size, units ("h", "m", "%", "am") smaller, like iOS widgets: 2h 14m. */
private fun bigDigits(value: String): AnnotatedString = buildAnnotatedString {
    value.forEach { c ->
        if (c.isDigit() || c == ':' || c == '—' || c == '°') append(c)
        else withStyle(SpanStyle(fontSize = 0.55.em, fontWeight = FontWeight.Medium)) { append(c) }
    }
}

/** Single-line text that steps its size down until it fits the width (keeps tiles tidy). */
@Composable
private fun FitText(text: AnnotatedString, color: Color, maxSize: TextUnit) {
    var size by remember(text) { mutableStateOf(maxSize) }
    var ready by remember(text) { mutableStateOf(false) }
    Text(
        text,
        color = color,
        fontSize = size,
        fontWeight = FontWeight.Light,
        letterSpacing = (-0.8).sp,
        maxLines = 1,
        softWrap = false,
        style = TabularStyle,
        onTextLayout = { result ->
            if (result.didOverflowWidth && size.value > 16f) size = (size.value * 0.9f).sp else ready = true
        },
        modifier = Modifier.drawWithContent { if (ready) drawContent() },
    )
}

// --- Today ------------------------------------------------------------------------------------

/**
 * Today's events as a full-width widget. Height = [rows] event rows (Settings, default 3), or
 * less if the app grid needs the space; extra events scroll inside.
 */
@Composable
private fun TodayCard(
    state: CalendarState,
    now: Long,
    rows: Int,
    onRequestPermission: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenEvent: (CalendarEvent) -> Unit,
) {
    val colors = LocalLaminarColors.current
    val rowPx = with(LocalDensity.current) { EventRowHeight.toPx() }
    val areaPx = animateFloatAsState(rows * rowPx, Motion.snappy, label = "todayHeight")

    val events = (state as? CalendarState.Events)?.events.orEmpty()
    val extra = events.size - rows
    // The whole card opens the calendar (so you can add an event); single events open themselves.
    val onCardClick = if (state is CalendarState.NoPermission) onRequestPermission else onOpenCalendar
    val shape = Radii.card

    Column(
        Modifier
            .fillMaxWidth()
            .pressable(onClick = onCardClick)
            .glass(colors, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("TODAY", color = colors.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp, modifier = Modifier.weight(1f))
            if (extra > 0) {
                Text("+$extra more", color = colors.faint, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
        Spacer(Modifier.height(6.dp))
        // Events area: [rows] tall, or whatever is left when home needs the space for apps.
        val scroll = rememberScrollState()
        Column(
            Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val h = minOf(areaPx.value.roundToInt(), constraints.maxHeight)
                    val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
                    layout(placeable.width, h) { placeable.place(0, 0) }
                }
                .fadingBottomEdge(scroll)
                .verticalScroll(scroll),
        ) {
            when (state) {
                CalendarState.NoPermission ->
                    Text("Tap to show events from your calendars", color = colors.muted, fontSize = 15.sp)
                is CalendarState.Events -> {
                    if (events.isEmpty()) {
                        Text("Free for the rest of the day", color = colors.content, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text("Tap to open your calendar", color = colors.muted, fontSize = 13.sp)
                    }
                    events.forEach { EventRow(it, now, onOpenEvent) }
                }
            }
        }
    }
}

private val EventRowHeight = 48.dp

/** Fades the last few dp while there's more to scroll, so a cut-off row reads as "scroll me". */
private fun Modifier.fadingBottomEdge(scroll: ScrollState): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (scroll.canScrollForward) {
            val h = 24.dp.toPx()
            drawRect(
                Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = size.height - h, endY = size.height),
                topLeft = Offset(0f, size.height - h),
                blendMode = BlendMode.DstIn,
            )
        }
    }

@Composable
private fun EventRow(event: CalendarEvent, now: Long, onOpen: (CalendarEvent) -> Unit) {
    val colors = LocalLaminarColors.current
    val subtitle = if (event.allDay) {
        listOfNotNull("All day", event.location).joinToString(" · ")
    } else {
        val range = "${Format.hm(event.begin)}–${Format.hm(event.end)}"
        listOfNotNull(range, Format.relative(event.begin, event.end, now) ?: event.location).joinToString(" · ")
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(EventRowHeight)
            .pressable { onOpen(event) }
            .padding(vertical = 5.dp),
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(Color(event.color).copy(alpha = 1f), RoundedCornerShape(2.dp)),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(event.title, color = colors.content, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = colors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TabularStyle)
        }
    }
}

// --- Media ------------------------------------------------------------------------------------

@Composable
private fun MediaCard(
    media: MediaInfo,
    onOpen: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier
            .padding(bottom = 12.dp)
            .fillMaxWidth()
            .pressable(onClick = onOpen)
            .glass(colors, Radii.card)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(54.dp).glassInset(colors, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (media.art != null) {
                Image(media.art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Outlined.MusicNote, null, tint = colors.muted)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(media.title, color = colors.content, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            media.artist?.let {
                Text(it, color = colors.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, "Previous", tint = colors.content) }
        IconButton(
            onClick = onPlayPause,
            modifier = Modifier.size(44.dp).background(colors.selected, CircleShape),
        ) {
            Icon(
                if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (media.isPlaying) "Pause" else "Play",
                tint = colors.onSelected,
            )
        }
        IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, "Next", tint = colors.content) }
    }
}
