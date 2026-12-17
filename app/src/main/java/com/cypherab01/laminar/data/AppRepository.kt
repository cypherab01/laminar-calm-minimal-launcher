package com.cypherab01.laminar.data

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
import com.cypherab01.laminar.system.LaunchOrigin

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

    /** Opens [app], growing its window out of the tapped icon when there is one (see [LaunchOrigin]). */
    fun launch(app: AppEntry): Boolean {
        val (bounds, options) = LaunchOrigin.take()
        return runCatching {
            launcherApps.startMainActivity(app.key.component, app.user, bounds, options)
        }.recoverCatching {
            // Some OEM builds reject custom launch animations: open it plainly instead.
            launcherApps.startMainActivity(app.key.component, app.user, null, null)
        }.isSuccess
    }

    fun openAppInfo(app: AppEntry) {
        runCatching { launcherApps.startAppDetailsActivity(app.key.component, app.user, null, null) }
    }

    fun uninstall(app: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /**
     * Best-effort defaults for the dock: phone, messages, contacts, browser, camera. Each is the
     * phone's own default for that role (Brave if it's the default browser, Samsung's dialer…).
     */
    fun defaultDock(apps: List<AppEntry>): List<Slot.App> = resolveRoles(apps, DOCK_ROLES)

    /**
     * Apps for a fresh home grid, in fill order (bottom row first, see [defaultHome]): video,
     * chat, Laminar Settings, gallery, calendar, email, notes, maps, files, calculator. Each is
     * whatever the phone uses for that role; roles with no app are skipped.
     */
    fun defaultHomeApps(apps: List<AppEntry>): List<Slot.App> {
        val settings = apps.firstOrNull { it.isSettings }?.let { Slot.App(it.key) }
        val before = resolveRoles(apps, HOME_ROLES_BEFORE_SETTINGS)
        val after = resolveRoles(apps, HOME_ROLES_AFTER_SETTINGS, exclude = before.map { it.key.component.packageName }.toSet())
        return before + listOfNotNull(settings) + after
    }

    /**
     * Fresh home grid (4 wide): Wi-Fi and Lock at the two ends of the bottom row, apps filling
     * the cells in between and the rows above, so Laminar Settings is easy to find.
     */
    fun defaultHome(apps: List<AppEntry>, columns: Int): Map<Int, Slot> {
        val buttons = mapOf(0 to Slot.Action(QuickAction.WIFI), columns - 1 to Slot.Action(QuickAction.LOCK))
        return applyHomeSelection(buttons, defaultHomeApps(apps), columns * MAX_HOME_ROWS, columns * MAX_HOME_ROWS)
    }

    private fun resolveRoles(apps: List<AppEntry>, roles: List<Role>, exclude: Set<String> = emptySet()): List<Slot.App> {
        val used = exclude.toMutableSet()
        val main = apps.filter { !it.isWorkProfile && !it.isSettings }
        return roles.mapNotNull { role ->
            val candidates = buildList {
                role.intent?.let { intent ->
                    // The user's default first, then anything else that handles the role.
                    context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                        ?.activityInfo?.packageName?.let(::add)
                    context.packageManager.queryIntentActivities(intent, 0).forEach { add(it.activityInfo.packageName) }
                }
                addAll(role.packages)
            }
            val app = candidates.firstNotNullOfOrNull { pkg -> main.firstOrNull { it.packageName == pkg && pkg !in used } }
            app?.also { used += it.packageName }?.let { Slot.App(it.key) }
        }
    }

    /** A home/dock role: the system's handler for [intent] if any, else the first installed of [packages]. */
    private class Role(val intent: Intent?, val packages: List<String> = emptyList())

    private companion object {
        fun category(c: String) = Intent(Intent.ACTION_MAIN).addCategory(c)

        val DOCK_ROLES = listOf(
            Role(Intent(Intent.ACTION_DIAL)),
            Role(category(Intent.CATEGORY_APP_MESSAGING)),
            Role(category(Intent.CATEGORY_APP_CONTACTS)),
            Role(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))),
            Role(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)),
        )
        val HOME_ROLES_BEFORE_SETTINGS = listOf(
            Role(null, listOf("com.google.android.youtube", "app.morphe.android.youtube", "app.revanced.android.youtube")),
            Role(null, listOf("com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.thoughtcrime.securesms")),
        )
        val HOME_ROLES_AFTER_SETTINGS = listOf(
            Role(category(Intent.CATEGORY_APP_GALLERY), listOf("com.google.android.apps.photos")),
            Role(category(Intent.CATEGORY_APP_CALENDAR)),
            Role(category(Intent.CATEGORY_APP_EMAIL)),
            Role(null, listOf("com.google.android.keep", "com.samsung.android.app.notes", "com.miui.notes",
                "com.coloros.note", "com.oneplus.note")),
            Role(category(Intent.CATEGORY_APP_MAPS)),
            Role(null, listOf("com.google.android.apps.nbu.files", "com.sec.android.app.myfiles",
                "com.mi.android.globalFileexplorer", "com.coloros.filemanager", "com.oneplus.filemanager",
                "com.google.android.documentsui", "com.android.documentsui")),
            Role(category(Intent.CATEGORY_APP_CALCULATOR)),
        )
    }

    fun close() = launcherApps.unregisterCallback(callback)
}
