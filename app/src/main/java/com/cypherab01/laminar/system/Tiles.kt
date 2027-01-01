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
import androidx.core.content.edit
import com.cypherab01.laminar.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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
            when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> {
                    AddedTiles.set(context, this, true)
                    toast("$label is already in Quick Settings")
                }
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> AddedTiles.set(context, this, true)
                // Declined, so it isn't there, whatever was remembered (e.g. from a restored backup).
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> AddedTiles.set(context, this, false)
            }
        }
    }
}

/**
 * Which tiles are in the panel. Android has no way to ask, so it's remembered from what the tiles are told:
 * added, removed, or shown (which also catches tiles added before this was tracked).
 */
object AddedTiles {
    private var state: MutableStateFlow<Set<LaminarTile>>? = null

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("tiles", Context.MODE_PRIVATE)

    @Synchronized
    private fun state(context: Context): MutableStateFlow<Set<LaminarTile>> = state ?: MutableStateFlow(
        LaminarTile.entries.filter { prefs(context).getBoolean(it.name, false) }.toSet(),
    ).also { state = it }

    fun flow(context: Context): StateFlow<Set<LaminarTile>> = state(context).asStateFlow()

    fun set(context: Context, tile: LaminarTile, added: Boolean) {
        val state = state(context)
        if ((tile in state.value) == added) return
        prefs(context).edit { putBoolean(tile.name, added) }
        state.update { if (added) it + tile else it - tile }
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

    override fun onTileAdded() = AddedTiles.set(this, LaminarTile.AUTO_BRIGHTNESS, true)
    override fun onTileRemoved() = AddedTiles.set(this, LaminarTile.AUTO_BRIGHTNESS, false)

    override fun onStartListening() {
        AddedTiles.set(this, LaminarTile.AUTO_BRIGHTNESS, true)
        show()
    }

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
    override fun onTileAdded() = AddedTiles.set(this, LaminarTile.LOCK, true)
    override fun onTileRemoved() = AddedTiles.set(this, LaminarTile.LOCK, false)

    override fun onStartListening() {
        AddedTiles.set(this, LaminarTile.LOCK, true)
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
