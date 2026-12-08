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
 * down to push it away). One [progress] drives everything: search's fade/rise, home's recede and
 * the keyboard's position (finger-controlled on Android 11+, see [ImeControl]). Gestures [dragTo]
 * the finger position and [settle] on release.
 */
@Stable
class SearchReveal {
    /** 0 = closed, 1 = open. Only read in graphicsLayer / layout so dragging never recomposes. */
    val progress = Animatable(0f)

    /** Last position set by a gesture or animation (snapTo is async, so gestures read this instead). */
    var target = 0f
        private set

    /** A finger is moving search right now (from home or within search). */
    var dragging by mutableStateOf(false)
        private set

    /** Following a finger or springing to rest after one: the keyboard tracks [progress] meanwhile. */
    var moving by mutableStateOf(false)
        private set

    /** Whether the search field should hold focus with the keyboard up (show/hide fallback below Android 11). */
    var keyboardWanted by mutableStateOf(false)

    private var generation = 0

    fun dragTo(scope: CoroutineScope, p: Float) {
        val v = p.coerceIn(0f, 1f)
        generation++
        target = v
        dragging = true
        moving = true
        scope.launch { progress.snapTo(v) }
        if (!keyboardWanted && v >= KEYBOARD_SHOW) keyboardWanted = true
        else if (keyboardWanted && v < KEYBOARD_HIDE) keyboardWanted = false
    }

    /**
     * Finger lifted. [velocity] is in progress/s (positive = towards open). Springs to the outcome
     * from the finger's speed; if that changes the overlay state, [open]/[close] tells the app.
     */
    fun settle(scope: CoroutineScope, velocity: Float, isOpen: Boolean, open: () -> Unit, close: () -> Unit) {
        val toOpen = shouldOpenSearch(target, velocity)
        dragging = false
        keyboardWanted = toOpen
        target = if (toOpen) 1f else 0f
        val gen = ++generation
        val to = target
        scope.launch {
            try {
                progress.animateTo(to, Motion.smooth, velocity)
            } finally {
                if (gen == generation) moving = false
            }
        }
        if (toOpen != isOpen) { if (toOpen) open() else close() }
    }

    /** Opened or closed by anything else (Back, Home, a launch, Close): animate to match. */
    suspend fun animateTo(open: Boolean) {
        val t = if (open) 1f else 0f
        if (target == t) return // a gesture already took it there (or is springing there)
        generation++
        target = t
        moving = false
        keyboardWanted = open
        progress.animateTo(t, Motion.smooth)
    }
}

/** Release rule: a clear flick wins; otherwise open if the finger got past 45 %. */
fun shouldOpenSearch(progress: Float, velocity: Float): Boolean = when {
    velocity > 1.5f -> true
    velocity < -1.5f -> false
    else -> progress > 0.45f
}
