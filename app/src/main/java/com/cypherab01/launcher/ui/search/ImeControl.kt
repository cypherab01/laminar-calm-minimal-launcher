package com.cypherab01.launcher.ui.search

import android.os.Build
import android.os.CancellationSignal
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
 * focused editor yet, IME busy), [finish] returns false and the caller shows/hides normally.
 */
@RequiresApi(Build.VERSION_CODES.R)
class ImeControl(private val view: View) : WindowInsetsAnimationControlListener {
    private var controller: WindowInsetsAnimationController? = null
    private var cancel: CancellationSignal? = null
    private var fraction = 0f

    /** A control request is pending or granted. */
    val active: Boolean get() = cancel != null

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

    private fun apply(c: WindowInsetsAnimationController) {
        if (!c.isReady) return
        val hidden = c.hiddenStateInsets.bottom
        val shown = c.shownStateInsets.bottom
        c.setInsetsAndAlpha(Insets.of(0, 0, 0, (hidden + (shown - hidden) * fraction).toInt()), 1f, fraction)
    }

    private fun reset() {
        controller = null
        cancel = null
    }

    override fun onReady(controller: WindowInsetsAnimationController, types: Int) {
        if (cancel == null) { controller.finish(fraction >= 0.5f); return }
        this.controller = controller
        apply(controller)
    }

    override fun onFinished(controller: WindowInsetsAnimationController) {
        if (this.controller === controller) reset()
    }

    override fun onCancelled(controller: WindowInsetsAnimationController?) {
        if (controller == null || this.controller === controller) reset()
    }
}

@Composable
fun rememberImeControl(): ImeControl? {
    val view = LocalView.current
    return remember(view) { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ImeControl(view) else null }
}
