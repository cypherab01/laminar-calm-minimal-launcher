package com.cypherab01.laminar.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.unit.dp
import com.cypherab01.laminar.ui.theme.Motion
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull

/** How home comes in or goes out (DESIGN.md §8). */
enum class HomeMotion {
    /** An app opens over home / home comes back from an app: content scales 0.92 ↔ 1 and fades (Pixel's numbers). */
    APP,

    /** Unlocking straight to home: content rises a little while it scales up and fades in. */
    UNLOCK,

    /** Double-tap to lock: content sinks back and fades just before the screen goes off. */
    LOCK,
}

/**
 * Home content's enter/leave motion: opening an app, coming back from one, locking, unlocking.
 *
 * A third-party launcher can't animate another app's window (that's a system-only permission),
 * so this moves only Laminar's own content, timed with the system's window animation, the way
 * Pixel Launcher's own content moves. One value ([progress], 0 = gone, 1 = at rest) read inside
 * `graphicsLayer`, so nothing recomposes. The background (mesh or wallpaper) never moves.
 *
 * The activity asks with [leave] / [hold] / [enter]; the animations themselves run in
 * composition ([Drive]), because Compose animations need its frame clock (running them from
 * `lifecycleScope` crashes). A newer request cancels the one still playing.
 */
@Stable
class HomeTransitions {
    val progress = Animatable(1f)
    var motion by mutableStateOf(HomeMotion.APP)
        private set

    private enum class Op { LEAVE, HOLD, ENTER }
    private data class Request(val id: Int, val op: Op, val kind: HomeMotion, val fromHidden: Boolean)
    private var request by mutableStateOf<Request?>(null)
    private var nextId = 0

    /** Home is gone or on its way out (an enter is still due). */
    val isAway: Boolean get() = request.let { it != null && it.op != Op.ENTER } || progress.targetValue < 1f

    /** Home goes out behind an opening app. */
    fun leave(kind: HomeMotion) = post(Op.LEAVE, kind, fromHidden = false)

    /** Home stays hidden (screen on but still locked) until [enter]. */
    fun hold(kind: HomeMotion) = post(Op.HOLD, kind, fromHidden = false)

    /** Home comes in. From hidden, unless a [leave] was cut short (then it reverses smoothly). */
    fun enter(kind: HomeMotion, fromHidden: Boolean = true) = post(Op.ENTER, kind, fromHidden)

    private fun post(op: Op, kind: HomeMotion, fromHidden: Boolean) {
        request = Request(nextId++, op, kind, fromHidden)
    }

    /** Runs the requested motion. Call once, from the composition that shows home. */
    @Composable
    fun Drive() {
        LaunchedEffect(this) {
            snapshotFlow { request }.filterNotNull().collectLatest { r ->
                when (r.op) {
                    Op.LEAVE -> animateLeave(r.kind)
                    Op.HOLD -> { motion = r.kind; progress.snapTo(0f) }
                    Op.ENTER -> animateEnter(r.kind, r.fromHidden)
                }
            }
        }
    }

    /** Suspends until home is gone. Composition scope only. */
    suspend fun animateLeave(kind: HomeMotion) {
        motion = kind
        if (kind == HomeMotion.LOCK) {
            progress.animateTo(0f, tween(LOCK_MS, easing = FastOutLinearInEasing))
        } else {
            progress.animateTo(0f, Motion.smooth)
        }
    }

    /** Suspends until home is back. Composition scope only. */
    suspend fun animateEnter(kind: HomeMotion, fromHidden: Boolean = true) {
        motion = kind
        if (fromHidden) progress.snapTo(0f)
        progress.animateTo(1f, if (kind == HomeMotion.UNLOCK) Motion.smooth else Motion.gentle)
    }

    /** Applies the motion to home content. Call from `graphicsLayer`. */
    fun applyTo(layer: GraphicsLayerScope) = with(layer) {
        val p = progress.value
        if (p >= 1f) return@with
        val from = when (motion) {
            HomeMotion.APP -> 0.92f
            HomeMotion.UNLOCK -> 0.94f
            HomeMotion.LOCK -> 0.96f
        }
        val s = from + (1f - from) * p
        scaleX *= s
        scaleY *= s
        alpha *= p
        if (motion == HomeMotion.UNLOCK) translationY += UnlockRise.toPx() * (1f - p)
    }

    companion object {
        const val LOCK_MS = 180
        private val UnlockRise = 32.dp
    }
}
