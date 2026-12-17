package com.cypherab01.laminar.system

import android.app.WallpaperManager
import android.content.Context
import android.content.res.Resources
import com.cypherab01.laminar.ui.theme.MeshPalette
import com.cypherab01.laminar.ui.theme.renderBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Writes a Laminar background to the phone's wallpaper and lock screen (Settings → Background →
 * Also set as phone wallpaper). On Android 12+ the system derives its Material You colours from
 * it, so the whole phone follows. Uses `SET_WALLPAPER` (a normal, install-time permission).
 */
object WallpaperSync {
    /** Renders [palette] at screen size and sets it. False if the device refuses wallpapers or it fails. */
    suspend fun apply(context: Context, palette: MeshPalette): Boolean = withContext(Dispatchers.Default) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            if (!wm.isWallpaperSupported || !wm.isSetWallpaperAllowed) return@runCatching false
            // Portrait screen size; the system centre-crops whatever it gets, and the gradient scales.
            val dm = Resources.getSystem().displayMetrics
            val width = minOf(dm.widthPixels, dm.heightPixels).coerceAtLeast(1)
            val height = maxOf(dm.widthPixels, dm.heightPixels).coerceAtLeast(1)
            val bitmap = renderBackground(palette, width, height)
            try {
                withContext(Dispatchers.IO) {
                    wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                }
            } finally {
                bitmap.recycle()
            }
            true
        }.getOrDefault(false)
    }
}
