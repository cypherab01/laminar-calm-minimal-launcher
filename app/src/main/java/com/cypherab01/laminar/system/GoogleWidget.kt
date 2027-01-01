package com.cypherab01.laminar.system

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.util.SizeF

/**
 * Hosts one widget: the Google app's own search bar, the "Google" style of the home search bar.
 * Android asks the user once before an app may show widgets, hence [begin] / [finish].
 * Google draws it and handles its taps (voice, Lens, AI Mode…, whatever the user set up in the Google app).
 */
class GoogleWidget(private val context: Context) {
    private val host = AppWidgetHost(context, HOST_ID)
    private val manager: AppWidgetManager? = AppWidgetManager.getInstance(context)

    private fun provider(): AppWidgetProviderInfo? = runCatching {
        val all = manager?.getInstalledProvidersForPackage(GoogleSearch.PACKAGE, Process.myUserHandle()).orEmpty()
        PROVIDERS.firstNotNullOfOrNull { name -> all.firstOrNull { it.provider.className.endsWith(name) } }
    }.getOrNull()

    sealed interface Begin {
        /** No Google app, or a version without the search widget. */
        data object Unavailable : Begin
        data class Ready(val id: Int) : Begin
        /** Launch [intent] for a result, then call [finish] with [id]. */
        data class Ask(val id: Int, val intent: Intent) : Begin
    }

    fun begin(): Begin {
        val info = provider() ?: return Begin.Unavailable
        // Only ever one widget: drop leftovers (e.g. a question that was never answered).
        host.appWidgetIds.forEach(host::deleteAppWidgetId)
        val id = host.allocateAppWidgetId()
        val allowed = runCatching { manager?.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null) == true }
            .getOrDefault(false)
        if (allowed) return Begin.Ready(id)
        return Begin.Ask(
            id,
            Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile),
        )
    }

    /** True when [id] may be shown; otherwise it's given back. */
    fun finish(id: Int, allowed: Boolean): Boolean {
        if (allowed && info(id) != null) return true
        delete(id)
        return false
    }

    fun delete(id: Int) { runCatching { host.deleteAppWidgetId(id) } }

    /** False for an id from a restored backup of another phone. */
    fun owns(id: Int): Boolean = runCatching { id in host.appWidgetIds }.getOrDefault(false)

    /** Null when the widget is gone (Google app removed or disabled). */
    fun info(id: Int): AppWidgetProviderInfo? = runCatching { manager?.getAppWidgetInfo(id) }.getOrNull()

    fun createView(activity: Context, id: Int, info: AppWidgetProviderInfo): AppWidgetHostView =
        host.createView(activity, id, info).apply { setPadding(0, 0, 0, 0) }

    /** Tells the widget its size in dp. */
    fun setSize(id: Int, widthDp: Int, heightDp: Int) {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES,
                    arrayListOf(SizeF(widthDp.toFloat(), heightDp.toFloat())))
            }
        }
        runCatching { manager?.updateAppWidgetOptions(id, options) }
    }

    fun start() { runCatching { host.startListening() } }
    fun stop() { runCatching { host.stopListening() } }

    private companion object {
        const val HOST_ID = 1
        /** Class names, newest first. */
        val PROVIDERS = listOf(".GoogleSearchWidgetProvider", ".SearchWidgetProvider")
    }
}
