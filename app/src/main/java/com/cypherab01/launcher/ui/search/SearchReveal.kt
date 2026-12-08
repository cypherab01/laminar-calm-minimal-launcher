package com.cypherab01.launcher.ui.search

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.cypherab01.launcher.ui.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Finger travel that takes search from closed (0) to fully open (1). */
val RevealDistance = 280.dp

/** Above this progress the keyboard comes up mid-gesture; below [KEYBOARD_HIDE] it goes away again. */
private const val KEYBOARD_SHOW = 0.5f
private const val KEYBOARD_HIDE = 0.35f

/**
 * How open search is, shared by the home page (swipe up to pull it in) and search itself (swipe
 * down to push it away). One [progress] drives everything: search's fade/rise, home's recede and,
 * past halfway, the keyboard. Gestures [dragTo] the finger position and [settle] on release.
 */
@Stable
class SearchReveal {
    /** 0 = closed, 1 = open. Only read in graphicsLayer / layout so dragging never recomposes. */
    val progress = Animatable(0f)

    /** Last position set by a gesture (progress.snapTo is async, so gestures read this instead). */
    var target = 0f
        private set

    /** A finger is moving search right now (from home or within search). */
    var dragging by mutableStateOf(false)
        private set

    /** Whether the search field should hold focus with the keyboard up. */
    var keyboardWanted by mutableStateOf(false)

    /** Fling speed (progress/s) handed from a committed gesture to the open/close animation. */
    private var handoffVelocity = 0f

    fun dragTo(scope: CoroutineScope, p: Float) {
        val v = p.coerceIn(0f, 1f)
        target = v
        dragging = true
        scope.launch { progress.snapTo(v) }
        if (!keyboardWanted && v >= KEYBOARD_SHOW) keyboardWanted = true
        else if (keyboardWanted && v < KEYBOARD_HIDE) keyboardWanted = false
    }

    /**
     * Finger lifted. [velocity] is in progress/s (positive = towards open). If the outcome changes
     * the overlay state, [open]/[close] is called and the overlay's own animation takes over with
     * this velocity; otherwise search springs back to where it was.
     */
    fun settle(scope: CoroutineScope, velocity: Float, isOpen: Boolean, open: () -> Unit, close: () -> Unit) {
        dragging = false
        val toOpen = shouldOpenSearch(target, velocity)
        keyboardWanted = toOpen
        target = if (toOpen) 1f else 0f
        if (toOpen != isOpen) {
            handoffVelocity = velocity
            if (toOpen) open() else close()
        } else {
            scope.launch { progress.animateTo(target, Motion.smooth, velocity) }
        }
    }

    /** Opened or closed by anything (gesture, Home, Back, a launch): animate to match. */
    suspend fun animateTo(open: Boolean) {
        target = if (open) 1f else 0f
        keyboardWanted = open
        val v = handoffVelocity
        handoffVelocity = 0f
        progress.animateTo(target, Motion.smooth, v)
    }
}

/** Release rule: a clear flick wins; otherwise open if the finger got past 45 %. */
fun shouldOpenSearch(progress: Float, velocity: Float): Boolean = when {
    velocity > 1.5f -> true
    velocity < -1.5f -> false
    else -> progress > 0.45f
}
