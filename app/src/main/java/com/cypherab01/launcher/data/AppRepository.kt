package com.cypherab01.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.Collator

/** Loads every launchable activity across user profiles and keeps the list fresh. */
class AppRepository(private val context: Context, private val scope: CoroutineScope) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val iconSizePx = (56 * context.resources.displayMetrics.density).toInt()

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private var loadJob: Job? = null

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = reload()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = reload()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = reload()
        override fun onPackagesAvailable(p: Array<out String>?, u: UserHandle?, r: Boolean) = reload()
        override fun onPackagesUnavailable(p: Array<out String>?, u: UserHandle?, r: Boolean) = reload()
    }

    init {
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        reload()
    }

    fun reload() {
        loadJob?.cancel()
        loadJob = scope.launch(Dispatchers.Default) { _apps.value = load() }
    }

    private fun load(): List<AppEntry> {
        val self = context.packageName
        val myUser = Process.myUserHandle()
        val collator = Collator.getInstance()
        val all = launcherApps.profiles.flatMap { user ->
            val serial = userManager.getSerialNumberForUser(user)
            launcherApps.getActivityList(null, user)
                // Laminar itself shows once, as "Laminar Settings" (main profile only).
                .filter { it.componentName.packageName != self || user == myUser }
                .map { info ->
                    val own = info.componentName.packageName == self
                    AppEntry(
                        key = AppKey(info.componentName, serial),
                        label = if (own) SETTINGS_LABEL else info.label.toString(),
                        user = user,
                        isWorkProfile = user != myUser,
                        icon = info.getBadgedIcon(0).toBitmap(iconSizePx, iconSizePx).asImageBitmap(),
                        info = info,
                        isSettings = own,
                    )
                }
        }
        val (own, others) = all.partition { it.isSettings }
        // Sorted A–Z, with Laminar Settings always last.
        return others.sortedWith { a, b -> collator.compare(a.label, b.label) } + own
    }

    fun launch(app: AppEntry): Boolean = runCatching {
        launcherApps.startMainActivity(app.key.component, app.user, null, null)
    }.isSuccess

    fun openAppInfo(app: AppEntry) {
        runCatching { launcherApps.startAppDetailsActivity(app.key.component, app.user, null, null) }
    }

    fun uninstall(app: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /** Best-effort defaults for the dock: phone, messages, contacts, browser, camera. */
    fun defaultDock(apps: List<AppEntry>): List<Slot> {
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CONTACTS),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        )
        val used = mutableSetOf<String>()
        return intents.map { intent ->
            val pkg = context.packageManager
                .resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
            val app = apps.firstOrNull { it.packageName == pkg && !it.isWorkProfile && pkg !in used }
            if (app != null) {
                used += app.packageName
                Slot.App(app.key)
            } else {
                Slot.Empty
            }
        }.filter { it != Slot.Empty }
    }

    fun close() = launcherApps.unregisterCallback(callback)
}
