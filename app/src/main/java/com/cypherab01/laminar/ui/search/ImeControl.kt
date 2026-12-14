package com.cypherab01.laminar.ui.search

import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import android.view.Choreographer
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsAnimationControlListener
import android.view.WindowInsetsAnimationController
import android.view.animation.LinearInterpolator
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import android.graphics.Insets

/**
 * Moves the keyboard with the finger, like Pixel Launcher's app drawer: the system hands us the
 * IME's position ([WindowInsetsAnimationController]) and we set it to any fraction between hidden
 * and shown. Android 11+ only; [rememberImeControl] returns null below that and search falls back
 * to plain show/hide.
 *
 * Use: [start] when a gesture begins (the search field must already hold focus), [setFraction]
 * every frame, [finish] when the motion comes to rest. If the system never grants control (no
 * focused editor yet, IME busy), [finish] returns false and the caller shows/hides normally;
 * [onDenied] fires as soon as the system refuses, so the caller doesn't have to wait.
 *
 * Granting takes as long as Android needs to connect the keyboard to the focused field (about
 * 90–170 ms measured on a Pixel, more when the keyboard app was idle), so the keyboard eases in
 * from hidden when control arrives instead of jumping to wherever the finger already is.
 */
@RequiresApi(Build.VERSION_CODES.R)
class ImeControl(private val view: View) : WindowInsetsAnimationControlListener {
    private var controller: WindowInsetsAnimationController? = null
    private var cancel: CancellationSignal? = null
    private var fraction = 0f

    /** A control request is pending or granted. */
    val active: Boolean get() = cancel != null

    /** Control has been granted and the keyboard follows [setFraction]. */
    val ready: Boolean get() = controller?.isReady == true

    /** Called when the system refuses control (before ever granting it). */
    var onDenied: (() -> Unit)? = null

    fun start(fromFraction: Float) {
        if (active) return
        fraction = fromFraction
        val signal = CancellationSignal()
        cancel = signal
        val insets = view.windowInsetsController ?: run { cancel = null; return }
        insets.controlWindowInsetsAnimation(WindowInsets.Type.ime(), -1, LinearInterpolator(), signal, this)
    }

    fun setFraction(f: Float) {
        fraction = f.coerceIn(0f, 1f)
        controller?.let { apply(it) }
    }

    /** Ends control with the keyboard [shown] or hidden. False if control was never granted. */
    fun finish(shown: Boolean): Boolean {
        val c = controller
        return if (c != null && c.isReady) {
            c.finish(shown)
            reset()
            true
        } else {
            cancel?.cancel()
            reset()
            false
        }
    }

    /** When control was granted; the keyboard eases in from hidden over [CATCH_UP_MS] from then. */
    private var readyAt = 0L
    private var framePosted = false
    private val frame = Choreographer.FrameCallback {
        framePosted = false
        controller?.let(::apply)
    }

    private fun apply(c: WindowInsetsAnimationController) {
        if (!c.isReady) return
        // Control usually arrives a few frames into the swipe, when search is already well open.
        // Jumping straight to that position looks like a late pop; ease in to catch up with the
        // finger instead (driven by frame callbacks, since the finger may be holding still).
        val t = ((SystemClock.uptimeMillis() - readyAt) / CATCH_UP_MS.toFloat()).coerceIn(0f, 1f)
        val f = fraction * (1f - (1f - t) * (1f - t) * (1f - t))
        val hidden = c.hiddenStateInsets.bottom
        val shown = c.shownStateInsets.bottom
        c.setInsetsAndAlpha(Insets.of(0, 0, 0, (hidden + (shown - hidden) * f).toInt()), 1f, f)
        if (t < 1f && !framePosted) {
            framePosted = true
            Choreographer.getInstance().postFrameCallback(frame)
        }
    }

    private fun reset() {
        controller = null
        cancel = null
        if (framePosted) {
            Choreographer.getInstance().removeFrameCallback(frame)
            framePosted = false
        }
    }

    private companion object {
        const val CATCH_UP_MS = 140L
    }

    override fun onReady(controller: WindowInsetsAnimationController, types: Int) {
        if (cancel == null) { controller.finish(fraction >= 0.5f); return }
        this.controller = controller
        readyAt = SystemClock.uptimeMillis()
        apply(controller)
    }

    override fun onFinished(controller: WindowInsetsAnimationController) {
        if (this.controller === controller) reset()
    }

    override fun onCancelled(controller: WindowInsetsAnimationController?) {
        val wasPending = cancel != null && this.controller == null
        if (controller == null || this.controller === controller) reset()
        if (wasPending) onDenied?.invoke()
    }
}

@Composable
fun rememberImeControl(): ImeControl? {
    val view = LocalView.current
    return remember(view) { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ImeControl(view) else null }
}
