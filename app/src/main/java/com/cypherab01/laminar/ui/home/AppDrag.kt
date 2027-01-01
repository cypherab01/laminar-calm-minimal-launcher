package com.cypherab01.laminar.ui.home

import com.cypherab01.laminar.ui.label
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.boundsInWindow
import com.cypherab01.laminar.system.LaunchOrigin
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cypherab01.laminar.LauncherViewModel
import com.cypherab01.laminar.data.AppEntry
import com.cypherab01.laminar.data.DEFAULT_HOME_COLUMNS
import com.cypherab01.laminar.data.Slot
import com.cypherab01.laminar.data.homeCell
import com.cypherab01.laminar.data.placeInCell
import com.cypherab01.laminar.data.Zone
import com.cypherab01.laminar.ui.AppIcon
import com.cypherab01.laminar.ui.icon
import com.cypherab01.laminar.ui.theme.LocalLaminarColors
import com.cypherab01.laminar.ui.theme.Motion
import com.cypherab01.laminar.ui.theme.Radii
import com.cypherab01.laminar.ui.theme.glass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Where a dragged item came from. */
sealed interface DragSource {
    data object Search : DragSource
    /** Already placed on the home grid or dock. */
    data class Placed(val zone: Zone) : DragSource
}

/** Where it would land if released now. */
sealed interface DropTarget {
    data class Place(val zone: Zone, val index: Int) : DropTarget
    /** Pill targets along the top while dragging. */
    data object Remove : DropTarget
    data object AppInfo : DropTarget
    data object Uninstall : DropTarget
}

/** User-installed app (system apps can't be uninstalled; Laminar itself isn't offered). */
val AppEntry.canUninstall: Boolean
    get() = !isSettings && !isWorkProfile &&
        (info.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0

/** What's being dragged: an app or a widget button. [app] is null for widget buttons. */
data class DragItem(val slot: Slot, val app: AppEntry?, val source: DragSource)

/** [homeCellCount] = home cells visible when it was dropped (room for a displaced item). */
data class Drop(val item: DragItem, val target: DropTarget, val homeCellCount: Int)

/**
 * Pixel-style drag and drop between search, the home grid and the dock.
 *
 * One instance lives in `LauncherRoot`. A drag starts with a long-press; the icon floats under
 * the finger ([DraggedIcon]); the grid or dock under the finger makes room and shows a ghost of
 * the icon where it will land; on release [applyDrop] saves the layout.
 *
 * The finger position is read only inside graphicsLayer lambdas, so moving doesn't recompose
 * anything; only [target] changes do.
 */
@Stable
class AppDragState {
    var item by mutableStateOf<DragItem?>(null)
        private set
    var target by mutableStateOf<DropTarget?>(null)
        private set

    private val pointerX = mutableFloatStateOf(0f)
    private val pointerY = mutableFloatStateOf(0f)
    val pointer: Offset get() = Offset(pointerX.floatValue, pointerY.floatValue)

    /** Registered by the home grid and the dock: root position → insert index, or null when not over it. */
    val indexAt = HashMap<Zone, (Offset, Slot) -> Int?>()
    /** Home cells visible on this screen (rows that fit × columns); set by the home grid. */
    var homeCellCount: Int = 0
    /** Apps per home row (user setting); set by the home grid. */
    var homeColumns: Int = DEFAULT_HOME_COLUMNS
    /** Root bounds of each pill target along the top (only while shown). */
    val actionZones = HashMap<DropTarget, Rect>()

    val active: Boolean get() = item != null
    val app: AppEntry? get() = item?.app
    val source: DragSource? get() = item?.source
    /**
     * Pill targets for the current drag, Pixel-style: from home/dock → Remove (+ App info for
     * apps); from the app list → App info (+ Uninstall for user-installed apps).
     */
    val actions: List<DropTarget>
        get() {
            val i = item ?: return emptyList()
            val app = i.app?.takeIf { !it.isSettings }
            return if (i.source is DragSource.Placed) {
                listOfNotNull(DropTarget.Remove, app?.let { DropTarget.AppInfo })
            } else {
                listOfNotNull(app?.let { DropTarget.AppInfo }, app?.takeIf { it.canUninstall }?.let { DropTarget.Uninstall })
            }
        }
    /** Over one of the pill targets. */
    val overAction: Boolean get() = target != null && target !is DropTarget.Place

    fun start(item: DragItem, root: Offset) {
        this.item = item
        moveTo(root)
    }

    fun moveTo(root: Offset) {
        pointerX.floatValue = root.x
        pointerY.floatValue = root.y
        val item = item ?: return
        val pill = actions.firstOrNull { actionZones[it]?.contains(root) == true }
        val t = pill ?: run {
            // Dock first: it's small and sits right under the grid.
            listOf(Zone.DOCK, Zone.HOME).firstNotNullOfOrNull { zone ->
                indexAt[zone]?.invoke(root, item.slot)?.let { DropTarget.Place(zone, it) }
            }
        }
        if (t != target) target = t
    }

    /** Ends the drag; returns the drop, or null if it was released over nothing. */
    fun finish(): Drop? {
        val i = item
        val t = target
        item = null
        target = null
        actionZones.clear()
        return if (i != null && t != null) Drop(i, t, homeCellCount) else null
    }

    /**
     * What the dock should show right now: while hovering it, the item sits at the target index
     * (drawn as a ghost); while dragged out of it, it keeps its old spot (drawn as an empty gap).
     */
    fun previewDock(items: List<Slot>): List<Slot> {
        val dragged = item?.slot ?: return items
        val t = target
        return if (t is DropTarget.Place && t.zone == Zone.DOCK) {
            (items - dragged).toMutableList().apply { add(t.index.coerceIn(0, size), dragged) }
        } else {
            items
        }
    }

    /**
     * What the home grid should show right now: the dragged item (as a ghost) in the target cell,
     * and whatever it pushes out already in its new cell — exactly what release will save.
     */
    fun previewHome(cells: Map<Int, Slot>): Map<Int, Slot> {
        val dragged = item?.slot ?: return cells
        val t = target
        if (t !is DropTarget.Place || t.zone != Zone.HOME) return cells
        val base = if (item?.source == DragSource.Placed(Zone.DOCK)) cells.filterValues { it != dragged } else cells
        return placeInCell(base, dragged, t.index, homeCellCount, homeColumns) ?: cells
    }

    /** How [slot] in [zone] should be drawn during a drag. */
    fun look(zone: Zone, slot: Slot): ItemLook {
        val dragged = item?.slot ?: return ItemLook.Normal
        if (slot != dragged) return ItemLook.Normal
        val t = target
        return when {
            t is DropTarget.Place && t.zone == zone -> ItemLook.Ghost
            item?.source == DragSource.Placed(zone) -> ItemLook.Gap
            else -> ItemLook.Normal
        }
    }
}

enum class ItemLook { Normal, Ghost, Gap }

/** Applies a finished drop to the saved layout. */
fun LauncherViewModel.applyDrop(drop: Drop) {
    val slot = drop.item.slot
    when (val t = drop.target) {
        is DropTarget.Place ->
            place(slot, (drop.item.source as? DragSource.Placed)?.zone, t.zone, t.index, drop.homeCellCount)
        DropTarget.Remove -> (drop.item.source as? DragSource.Placed)?.let {
            removeWithUndo(it.zone, slot, slot.label(appsByKey.value))
        }
        DropTarget.AppInfo -> drop.item.app?.let(::appInfo)
        DropTarget.Uninstall -> drop.item.app?.let(::uninstall)
    }
}

/**
 * Home grid hit test: the cell under [root] in a grid of [rows] × [columns] cells,
 * bottom-aligned in [area]. Null outside the grid or when [slot] can't go there (no room for
 * the item it would push out).
 */
fun homeCellAt(
    root: Offset,
    area: Rect,
    rows: Int,
    columns: Int,
    cellHeight: Float,
    cells: Map<Int, Slot>,
    slot: Slot,
): Int? {
    if (rows <= 0 || area == Rect.Zero || !area.contains(root)) return null
    val top = area.bottom - rows * cellHeight
    if (root.y < top) return null
    val rowFromTop = ((root.y - top) / cellHeight).toInt().coerceIn(0, rows - 1)
    val col = ((root.x - area.left) / (area.width / columns)).toInt().coerceIn(0, columns - 1)
    val cell = homeCell(rows - 1 - rowFromTop, col, columns)
    return cell.takeIf { placeInCell(cells, slot, it, rows * columns, columns) != null }
}

/**
 * Hit test for an evenly spaced layout of [columns] per row, bottom-aligned in [area]
 * (the home grid) or a single row (the dock). Returns the insert index for [slot], or null.
 */
fun gridIndexAt(
    root: Offset,
    area: Rect,
    items: List<Slot>,
    slot: Slot,
    capacity: Int,
    columns: Int,
    cellHeight: Float,
    /** True for the dock: its items spread evenly over the full width. */
    spread: Boolean,
): Int? {
    if (area == Rect.Zero || !area.contains(root)) return null
    val present = slot in items
    if (!present && items.size >= capacity) return null
    val count = minOf(if (present) items.size else items.size + 1, capacity).coerceAtLeast(1)
    val cols = minOf(columns, count)
    val rows = (count + columns - 1) / columns
    val top = area.bottom - rows * cellHeight
    val row = ((root.y - top) / cellHeight).toInt().coerceIn(0, rows - 1)
    val width = area.width / (if (spread) cols else columns)
    val col = ((root.x - area.left) / width).toInt().coerceIn(0, columns - 1)
    return (row * columns + col).coerceIn(0, count - 1)
}

/**
 * Tap → [onTap]; long-press → starts dragging [item] (released without moving: nothing happens;
 * Remove / App info / Uninstall are drop targets). Swipes that start before
 * the long-press timeout are left alone, so lists still scroll and home still swipes up/down.
 */
fun Modifier.dragSource(
    item: DragItem,
    drag: AppDragState,
    onTap: () -> Unit,
    onDrop: (Drop?) -> Unit,
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val press = remember { Animatable(0f) }
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    this
        .onGloballyPositioned { holder[0] = it }
        .graphicsLayer {
            val p = press.value
            scaleX = 1f - 0.06f * p
            scaleY = 1f - 0.06f * p
        }
        .pointerInput(item) {
            awaitEachGesture {
                val down = awaitFirstDown()
                // Keeps the home page's own tap / long-press (lock, settings) out of this touch.
                down.consume()
                // Not pressed yet: this touch may be the start of a scroll or swipe (as Android's own lists do).
                val pressing = scope.launch {
                    delay(PRESS_DELAY_MS)
                    press.animateTo(1f, Motion.press)
                }
                var released = false
                val longPressed = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            // When the system takes over the touch (edge back swipe, notification
                            // pull), Compose delivers an already-consumed "up". Only a real lift
                            // is a tap; otherwise the app would open under the back gesture.
                            released = change != null && !change.isConsumed
                            change?.consume()
                            break
                        }
                        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                    }
                } == null
                pressing.cancel()
                scope.launch {
                    // A quick tap is over before the delay: still give it its little dip.
                    if (released && press.value < 0.5f) press.animateTo(1f, Motion.press)
                    press.animateTo(0f, Motion.press)
                }
                if (!longPressed) {
                    if (released) {
                        // An app opened by this tap grows out of this item (see LaunchOrigin).
                        holder[0]?.takeIf { it.isAttached }?.let { LaunchOrigin.record(view, it.boundsInWindow()) }
                        onTap()
                    }
                    return@awaitEachGesture
                }

                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val coords = holder[0] ?: return@awaitEachGesture
                val startRoot = coords.localToRoot(down.position)
                drag.start(item, startRoot)
                var moved = false
                var cancelled = false
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                    if (change == null) { cancelled = true; break }
                    if (!change.pressed) {
                        cancelled = change.isConsumed // system gesture took the touch
                        break
                    }
                    change.consume()
                    // Convert with the *current* coordinates: the item may move while the grid reorders.
                    val root = holder[0]?.takeIf { it.isAttached }?.localToRoot(change.position) ?: continue
                    if (!moved && (root - startRoot).getDistance() > viewConfiguration.touchSlop * 2) moved = true
                    drag.moveTo(root)
                }
                if (cancelled || !moved) drag.finish() else onDrop(drag.finish())
            }
        }
}

/** How long a finger must rest on an app before it looks pressed (Android's tap timeout). */
private const val PRESS_DELAY_MS = 100L

/** The icon that follows the finger, drawn above everything. */
@Composable
fun DraggedIcon(drag: AppDragState) {
    val item = drag.item ?: return
    val colors = LocalLaminarColors.current
    val half = with(LocalDensity.current) { 32.dp.toPx() }
    val lift by animateFloatAsState(if (drag.overAction) 0.85f else 1.12f, Motion.snappy, label = "lift")
    Box(
        Modifier.graphicsLayer {
            val p = drag.pointer
            translationX = p.x - half
            // Sit slightly above the finger so it stays visible.
            translationY = p.y - half * 1.6f
            scaleX = lift
            scaleY = lift
            alpha = if (drag.overAction) 0.6f else 1f
            shadowElevation = 12.dp.toPx()
            shape = CircleShape
            clip = false
        },
    ) {
        val app = item.app
        val action = (item.slot as? Slot.Action)?.action
        when {
            app != null -> AppIcon(app, 64.dp)
            action != null -> Box(
                Modifier.size(64.dp).background(colors.selected, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(action.icon(true), action.label, tint = colors.onSelected, modifier = Modifier.size(28.dp))
            }
        }
    }
}

/**
 * Pill targets along the top while dragging (see [AppDragState.actions]): Remove, App info,
 * Uninstall. Each pill owns a generous band, its share of the width from the top of the screen
 * to just below the pill, so it's easy to hit with a thumb.
 */
@Composable
fun DragActions(drag: AppDragState) {
    val actions = drag.actions
    if (actions.isEmpty()) return
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        actions.forEach { action ->
            ActionPill(
                action = action,
                over = drag.target == action,
                modifier = Modifier.onGloballyPositioned { c ->
                    val pos = c.localToRoot(Offset.Zero)
                    val bottom = pos.y + c.size.height
                    drag.actionZones[action] = Rect(pos.x - 20f, 0f, pos.x + c.size.width + 20f, bottom + 40f)
                },
            )
        }
    }
}

@Composable
private fun ActionPill(action: DropTarget, over: Boolean, modifier: Modifier) {
    val colors = LocalLaminarColors.current
    val destructive = action != DropTarget.AppInfo
    val tint = when {
        over && destructive -> Color(0xFFFF453A)
        over -> colors.accent
        else -> colors.content
    }
    val (icon, label) = when (action) {
        DropTarget.Remove -> Icons.Outlined.Close to "Remove"
        DropTarget.Uninstall -> Icons.Outlined.DeleteOutline to "Uninstall"
        else -> Icons.Outlined.Info to "App info"
    }
    val scale by animateFloatAsState(if (over) 1.08f else 1f, Motion.snappy, label = "pill")
    Row(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .glass(colors, Radii.pill)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = tint, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
