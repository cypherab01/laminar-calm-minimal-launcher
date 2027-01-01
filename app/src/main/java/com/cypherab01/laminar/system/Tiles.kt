package com.cypherab01.laminar.system

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.annotation.DrawableRes
import com.cypherab01.laminar.R

/** Laminar's tiles for Android's Quick Settings panel (next to Flashlight, Wi-Fi…). */
enum class LaminarTile(val label: String, val service: Class<out TileService>, @param:DrawableRes val icon: Int) {
    AUTO_BRIGHTNESS("Auto-brightness", AutoBrightnessTile::class.java, R.drawable.ic_tile_auto_brightness),
    LOCK("Lock screen", LockTile::class.java, R.drawable.ic_tile_lock);

    /** Android 13+ offers to add the tile; before that only the user can, from the panel's edit page. */
    fun requestAdd(context: Context) {
        fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return toast("Open Quick Settings, tap the pencil and drag in “$label”")
        }
        context.getSystemService(StatusBarManager::class.java)?.requestAddTileService(
            ComponentName(context, service), label, Icon.createWithResource(context, icon), context.mainExecutor,
        ) { result ->
            if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) toast("$label is already in Quick Settings")
        }
    }
}

/** Set by the Lock tile when the accessibility service is off; Laminar then shows its disclosure. */
object TileRequests {
    @Volatile private var accessibility = false
    fun askAccessibility() { accessibility = true }
    fun takeAccessibility(): Boolean = accessibility.also { accessibility = false }
}

@SuppressLint("StartActivityAndCollapseDeprecated")
private fun TileService.openAndCollapse(intent: Intent) {
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
    } else {
        @Suppress("DEPRECATION")
        startActivityAndCollapse(intent)
    }
}

/** Toggles adaptive brightness. Needs "Modify system settings"; without it, a tap opens that page. */
class AutoBrightnessTile : TileService() {
    private fun isOn() = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) ==
        Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC

    override fun onStartListening() = show()

    private fun show() {
        val tile = qsTile ?: return
        tile.state = if (isOn()) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onClick() {
        if (!Settings.System.canWrite(this)) {
            openAndCollapse(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName")))
            return
        }
        Settings.System.putInt(
            contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE,
            if (isOn()) Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL else Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC,
        )
        show()
    }
}

/** Locks the screen through the accessibility service, like double-tap on home (fingerprint keeps working). */
class LockTile : TileService() {
    override fun onStartListening() {
        val tile = qsTile ?: return
        tile.state = if (LockAccessibilityService.lockSupported) Tile.STATE_INACTIVE else Tile.STATE_UNAVAILABLE
        tile.updateTile()
    }

    override fun onClick() {
        if (LockAccessibilityService.lockScreen() || !LockAccessibilityService.lockSupported) return
        // Service off: Laminar explains why it's needed first (Play policy), never straight to Android's page.
        TileRequests.askAccessibility()
        openAndCollapse(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(packageName))
    }
}
