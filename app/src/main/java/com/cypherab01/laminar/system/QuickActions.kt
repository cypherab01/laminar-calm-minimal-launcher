package com.cypherab01.laminar.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import com.cypherab01.laminar.data.QuickAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActionStates(
    val wifiOn: Boolean = false,
    val autoBrightnessOn: Boolean = false,
    val torchOn: Boolean = false,
) {
    fun isActive(action: QuickAction): Boolean = when (action) {
        QuickAction.WIFI -> wifiOn
        QuickAction.AUTO_BRIGHTNESS -> autoBrightnessOn
        QuickAction.FLASHLIGHT -> torchOn
        QuickAction.LOCK, QuickAction.MOBILE_DATA -> false
    }
}

/**
 * Executes [QuickAction]s and tracks their on/off state for the tiles.
 *
 * [onNeedAccessibility] is called when Lock needs the accessibility service and it is off. The UI
 * must show the prominent disclosure (Play policy) before any accessibility settings page opens,
 * so this class never opens that page itself.
 */
class QuickActions(private val context: Context, private val onNeedAccessibility: () -> Unit = {}) {
    private val wifi = context.applicationContext.getSystemService(WifiManager::class.java)
    private val camera = context.getSystemService(CameraManager::class.java)
    private val torchCameraId: String? = runCatching {
        camera.cameraIdList.firstOrNull {
            camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    private val _states = MutableStateFlow(ActionStates())
    val states: StateFlow<ActionStates> = _states.asStateFlow()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) _states.value = _states.value.copy(torchOn = enabled)
        }
    }

    init {
        runCatching { camera.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper())) }
        refresh()
    }

    fun refresh() {
        _states.value = _states.value.copy(
            wifiOn = runCatching { wifi.isWifiEnabled }.getOrDefault(false),
            autoBrightnessOn = Settings.System.getInt(
                context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0,
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC,
        )
    }

    fun canWriteSettings(): Boolean = Settings.System.canWrite(context)

    fun run(action: QuickAction) {
        when (action) {
            QuickAction.LOCK -> lock()
            QuickAction.WIFI -> wifi()
            QuickAction.MOBILE_DATA -> mobileData()
            QuickAction.AUTO_BRIGHTNESS -> toggleAutoBrightness()
            QuickAction.FLASHLIGHT -> toggleTorch()
        }
        refresh()
    }

    /** True when the screen is being locked; otherwise explains why or asks for accessibility access. */
    fun lock(): Boolean {
        if (LockAccessibilityService.lockScreen()) return true
        if (!LockAccessibilityService.lockSupported) {
            toast("Locking from the launcher needs Android 9 or newer")
            return false
        }
        onNeedAccessibility()
        return false
    }

    @SuppressLint("MissingPermission")
    private fun wifi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Apps can no longer toggle Wi-Fi directly; the system panel is one tap away.
            start(Intent(Settings.Panel.ACTION_WIFI))
        } else {
            @Suppress("DEPRECATION")
            wifi.isWifiEnabled = !wifi.isWifiEnabled
        }
    }

    private fun mobileData() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            start(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
        } else {
            start(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS))
        }
    }

    private fun toggleAutoBrightness() {
        if (!canWriteSettings()) {
            toast("Allow Laminar to modify system settings")
            openWriteSettingsPermission()
            return
        }
        val auto = _states.value.autoBrightnessOn
        Settings.System.putInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            if (auto) Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL else Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC,
        )
        toast(if (auto) "Auto-brightness off" else "Auto-brightness on")
    }

    private fun toggleTorch() {
        val id = torchCameraId ?: return toast("No flashlight on this device")
        runCatching { camera.setTorchMode(id, !_states.value.torchOn) }
            .onFailure { toast("Flashlight is busy") }
    }

    fun openWriteSettingsPermission() =
        start(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")))

    private fun start(intent: Intent) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    fun close() = runCatching { camera.unregisterTorchCallback(torchCallback) }
}

/** Pulls down the notification shade: accessibility global action, else the status-bar service. */
@SuppressLint("WrongConstant")
fun expandNotificationShade(context: Context) {
    if (LockAccessibilityService.openNotifications()) return
    runCatching {
        val service = context.getSystemService("statusbar")
        Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(service)
    }
}
