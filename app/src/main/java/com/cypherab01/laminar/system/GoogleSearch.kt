package com.cypherab01.laminar.system

import android.content.Context
import android.content.Intent

/**
 * The Google app's own search screen, opened by the home search bar (Settings → Home → Google search bar).
 * Laminar sends it nothing: typing happens in the Google app. The app is listed under `<queries>` in the manifest.
 */
object GoogleSearch {
    const val PACKAGE = "com.google.android.googlequicksearchbox"

    /** Installed and not disabled (debloating often only disables it). */
    fun isAvailable(context: Context): Boolean =
        runCatching { context.packageManager.getApplicationInfo(PACKAGE, 0).enabled }.getOrDefault(false)

    /** Opens the search field, or failing that the Google app itself. False when neither opens. */
    fun open(context: Context): Boolean {
        val (bounds, options) = LaunchOrigin.take()
        val intents = listOfNotNull(
            // What Google's own home-screen widget and older launchers use; then the system-wide search action.
            Intent("$PACKAGE.GOOGLE_SEARCH").setPackage(PACKAGE),
            Intent("android.search.action.GLOBAL_SEARCH").setPackage(PACKAGE),
            context.packageManager.getLaunchIntentForPackage(PACKAGE),
        )
        return intents.any { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).sourceBounds = bounds
            runCatching { context.startActivity(intent, options) }.isSuccess
        }
    }
}
