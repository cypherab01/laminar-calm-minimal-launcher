package com.cypherab01.laminar.system

import android.app.ActivityOptions
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import androidx.compose.ui.geometry.Rect as ComposeRect
import kotlin.math.roundToInt

/**
 * Where the last tapped icon sits, so the app that opens grows out of it.
 *
 * Pixel Launcher drives the opening window itself (remote animations, a system-only permission).
 * The closest a third-party launcher gets is [ActivityOptions.makeScaleUpAnimation]: the system
 * scales the new window up from the icon's bounds. The tap records the icon here; the launch a
 * moment later takes it. A record older than [MAX_AGE_MS] is ignored, so a launch that didn't
 * come from a tap (Enter in search, the code screen) uses the normal system animation.
 * Main thread only.
 */
object LaunchOrigin {
    private const val MAX_AGE_MS = 600L

    private var bounds: Rect? = null
    private var options: Bundle? = null
    private var at = 0L

    /** [inWindow] = the tapped item's bounds in window coordinates (Compose `boundsInWindow()`). */
    fun record(view: View, inWindow: ComposeRect) {
        if (inWindow.isEmpty) return clear()
        val root = view.rootView
        val x = inWindow.left.roundToInt()
        val y = inWindow.top.roundToInt()
        val w = inWindow.width.roundToInt()
        val h = inWindow.height.roundToInt()
        val loc = IntArray(2).also(root::getLocationOnScreen)
        bounds = Rect(loc[0] + x, loc[1] + y, loc[0] + x + w, loc[1] + y + h)
        options = ActivityOptions.makeScaleUpAnimation(root, x, y, w, h).toBundle()
        at = SystemClock.uptimeMillis()
    }

    fun clear() {
        bounds = null
        options = null
    }

    /** Source bounds (screen) and launch options for the next launch, or nulls. Clears the record. */
    fun take(): Pair<Rect?, Bundle?> {
        val fresh = SystemClock.uptimeMillis() - at <= MAX_AGE_MS
        val result = if (fresh) bounds to options else null to null
        clear()
        return result
    }
}
