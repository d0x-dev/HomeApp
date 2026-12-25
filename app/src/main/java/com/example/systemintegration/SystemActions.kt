package com.example.systemintegration

import android.app.Activity
import android.app.NotificationManager
import android.app.UiModeManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.example.core.InstalledApp

data class DeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val volumePercent: Int = 50,
    val maxVolume: Int = 15,
    val currentVolume: Int = 8,
    val isAutoRotateOn: Boolean = false,
    val isTorchOn: Boolean = false,
    val isTorchAvailable: Boolean = false,
    val isNightModeOn: Boolean = false,
    val canWriteSettings: Boolean = false,
    val isDndOn: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val isNotificationAccessGranted: Boolean = false
)

/**
 * Wraps real, supported Android system APIs and native Settings Panels.
 * Never simulates toggles that Android restricts.
 */
object SystemActions {

    fun launchApp(context: Context, app: InstalledApp): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                val fallback = context.packageManager.getLaunchIntentForPackage(app.packageName)
                    ?: return false
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
                true
            }.getOrDefault(false)
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent)
    }

    fun uninstallApp(context: Context, packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent)
    }

    fun openDefaultLauncherPicker(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                if (context is Activity) {
                    runCatching { context.startActivity(intent) }.onFailure {
                        startSafely(context, Intent(Settings.ACTION_HOME_SETTINGS))
                    }
                    return
                }
            }
        }
        if (!startSafely(context, Intent(Settings.ACTION_HOME_SETTINGS))) {
            startSafely(context, Intent(Settings.ACTION_SETTINGS))
        }
    }

    fun isDefaultLauncher(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        val ri = context.packageManager.resolveActivity(intent, 0)
        return ri?.activityInfo?.packageName == context.packageName
    }

    fun isNotificationAccessEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        return flat.contains(context.packageName)
    }

    fun openNotificationAccessSettings(context: Context) {
        startSafely(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    fun openWifiPanel(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        if (!startSafely(context, intent)) {
            startSafely(context, Intent(Settings.ACTION_WIFI_SETTINGS))
        }
    }

    fun openBluetoothSettings(context: Context) {
        startSafely(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    fun openAirplaneSettings(context: Context) {
        startSafely(context, Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
    }

    fun openDndSettings(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm != null && nm.isNotificationPolicyAccessGranted) {
            runCatching {
                val target = if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
                    NotificationManager.INTERRUPTION_FILTER_PRIORITY
                } else {
                    NotificationManager.INTERRUPTION_FILTER_ALL
                }
                nm.setInterruptionFilter(target)
                return
            }
        }
        startSafely(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    }

    fun openVolumePanel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (startSafely(context, Intent(Settings.Panel.ACTION_VOLUME))) return
        }
        startSafely(context, Intent(Settings.ACTION_SOUND_SETTINGS))
    }

    fun openDisplaySettings(context: Context) {
        startSafely(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))
    }

    fun openWriteSettingsPermission(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        startSafely(context, intent)
    }

    fun openBatterySettings(context: Context) {
        startSafely(context, Intent(Intent.ACTION_POWER_USAGE_SUMMARY))
    }

    fun openSystemSettings(context: Context) {
        startSafely(context, Intent(Settings.ACTION_SETTINGS))
    }

    fun openDarkModeSettings(context: Context) {
        startSafely(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))
    }

    fun openClockApp(context: Context) {
        if (!startSafely(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))) {
            startSafely(context, Intent(Settings.ACTION_DATE_SETTINGS))
        }
    }

    fun openCalendarApp(context: Context) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
        }
        if (!startSafely(context, intent)) {
            startSafely(context, Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time/")))
        }
    }

    fun openWeatherOrSearch(context: Context) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://weather.com"))
        startSafely(context, intent)
    }

    fun openCamera(context: Context) {
        startSafely(context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
    }

    fun dialContact(context: Context, number: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
        startSafely(context, intent)
    }

    fun setMediaVolume(context: Context, volume: Int) {
        runCatching {
            val audio = context.getSystemService(AudioManager::class.java) ?: return
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume.coerceIn(0, max), 0)
        }
    }

    fun sendMediaKey(context: Context, keyCode: Int) {
        runCatching {
            val audio = context.getSystemService(AudioManager::class.java) ?: return
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    fun findTorchCameraId(context: Context): String? = runCatching {
        val cm = context.getSystemService(CameraManager::class.java) ?: return null
        cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
    }.getOrNull()

    fun setTorch(context: Context, enabled: Boolean): Boolean = runCatching {
        val cm = context.getSystemService(CameraManager::class.java) ?: return false
        val id = findTorchCameraId(context) ?: return false
        cm.setTorchMode(id, enabled)
        true
    }.getOrDefault(false)

    fun setSystemBrightness(context: Context, activity: Activity?, fraction: Float) {
        val clamped = fraction.coerceIn(0.05f, 1f)
        activity?.window?.let { win ->
            val lp = win.attributes
            lp.screenBrightness = clamped
            win.attributes = lp
        }
        if (Settings.System.canWrite(context)) {
            runCatching {
                val value = (clamped * 255f).toInt().coerceIn(1, 255)
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
            }
        }
    }

    fun toggleAutoRotate(context: Context): Boolean {
        if (!Settings.System.canWrite(context)) {
            openWriteSettingsPermission(context)
            return false
        }
        return runCatching {
            val current = Settings.System.getInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                0
            )
            val next = if (current == 1) 0 else 1
            Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, next)
            true
        }.getOrDefault(false)
    }

    fun readTelemetry(context: Context, isTorchOn: Boolean): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale) else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val audio = context.getSystemService(AudioManager::class.java)
        val maxVol = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
        val curVol = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val volPct = if (maxVol > 0) curVol * 100 / maxVol else 0

        val autoRotate = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        }.getOrDefault(false)

        val nm = context.getSystemService(NotificationManager::class.java)
        val dnd = nm != null && nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        val uiMode = context.getSystemService(UiModeManager::class.java)
        val nightOn = uiMode?.nightMode == UiModeManager.MODE_NIGHT_YES

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = charging,
            volumePercent = volPct,
            maxVolume = maxVol,
            currentVolume = curVol,
            isAutoRotateOn = autoRotate,
            isTorchOn = isTorchOn,
            isTorchAvailable = findTorchCameraId(context) != null,
            isNightModeOn = nightOn,
            canWriteSettings = Settings.System.canWrite(context),
            isDndOn = dnd,
            isDefaultLauncher = isDefaultLauncher(context),
            isNotificationAccessGranted = isNotificationAccessEnabled(context)
        )
    }

    fun startSafely(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ContextCompat.startActivity(context, intent, null)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}
