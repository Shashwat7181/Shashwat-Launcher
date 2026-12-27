package com.example.util

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.SearchManager
import android.app.role.RoleManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognizerIntent
import java.util.Calendar

data class DeviceResourceStats(
  val ramUsedBytes: Long,
  val ramTotalBytes: Long,
  val storageUsedBytes: Long,
  val storageTotalBytes: Long,
) {
  val ramUsedFraction: Float
    get() = if (ramTotalBytes > 0L) (ramUsedBytes.toFloat() / ramTotalBytes.toFloat()).coerceIn(0f, 1f) else 0f

  val storageUsedFraction: Float
    get() = if (storageTotalBytes > 0L) (storageUsedBytes.toFloat() / storageTotalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class AppScreenTimeEntry(
  val packageName: String,
  val label: String,
  val durationMillis: Long,
)

data class ScreenTimeSummary(
  val hasPermission: Boolean,
  val totalMillis: Long = 0L,
  val topApps: List<AppScreenTimeEntry> = emptyList(),
)

/**
 * Lightweight wrappers around real Android system controls for quick toggles,
 * gestures, search intents, RAM/storage telemetry, and UsageStatsManager screen time.
 */
object SystemControls {

  @SuppressLint("WrongConstant", "PrivateApi")
  fun expandNotificationPanel(context: Context): Boolean {
    return try {
      val service = context.getSystemService("statusbar") ?: return false
      val statusBarManager = Class.forName("android.app.StatusBarManager")
      val expandMethod = statusBarManager.getMethod("expandNotificationsPanel")
      expandMethod.invoke(service)
      true
    } catch (_: Exception) {
      false
    }
  }

  fun findTorchCameraId(context: Context): String? {
    return try {
      val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
      manager.cameraIdList.firstOrNull { id ->
        val chars = manager.getCameraCharacteristics(id)
        chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
      }
    } catch (_: Exception) {
      null
    }
  }

  fun setTorchEnabled(context: Context, enabled: Boolean): Boolean {
    return try {
      val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
      val cameraId = findTorchCameraId(context) ?: return false
      manager.setTorchMode(cameraId, enabled)
      true
    } catch (_: Exception) {
      false
    }
  }

  fun hasWriteSettingsPermission(context: Context): Boolean = Settings.System.canWrite(context)

  fun openWriteSettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    safeStartActivity(context, intent)
  }

  fun getSystemBrightness(context: Context): Int {
    return try {
      Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        .coerceIn(0, 255)
    } catch (_: Exception) {
      128
    }
  }

  fun setSystemBrightness(context: Context, value: Int): Boolean {
    if (!hasWriteSettingsPermission(context)) return false
    return try {
      Settings.System.putInt(
        context.contentResolver,
        Settings.System.SCREEN_BRIGHTNESS_MODE,
        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
      )
      Settings.System.putInt(
        context.contentResolver,
        Settings.System.SCREEN_BRIGHTNESS,
        value.coerceIn(10, 255),
      )
      true
    } catch (_: Exception) {
      false
    }
  }

  fun isAutoRotateEnabled(context: Context): Boolean {
    return try {
      Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
    } catch (_: Exception) {
      false
    }
  }

  fun setAutoRotateEnabled(context: Context, enabled: Boolean): Boolean {
    if (!hasWriteSettingsPermission(context)) return false
    return try {
      Settings.System.putInt(
        context.contentResolver,
        Settings.System.ACCELEROMETER_ROTATION,
        if (enabled) 1 else 0,
      )
      true
    } catch (_: Exception) {
      false
    }
  }

  fun openWifiSettings(context: Context) {
    val panelIntent =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        Intent(Settings.Panel.ACTION_WIFI)
      } else {
        Intent(Settings.ACTION_WIFI_SETTINGS)
      }
    if (!safeStartActivity(context, panelIntent)) {
      safeStartActivity(context, Intent(Settings.ACTION_WIFI_SETTINGS))
    }
  }

  fun openBluetoothSettings(context: Context) {
    safeStartActivity(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
  }

  fun openClockApp(context: Context) {
    if (!safeStartActivity(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))) {
      safeStartActivity(context, Intent(Settings.ACTION_DATE_SETTINGS))
    }
  }

  fun launchVoiceSearch(context: Context): Boolean {
    val intent =
      Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
        putExtra(
          RecognizerIntent.EXTRA_LANGUAGE_MODEL,
          RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH,
        )
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return safeStartActivity(context, intent)
  }

  fun launchWebSearch(context: Context, query: String): Boolean {
    val trimmed = query.trim()
    val searchIntent =
      Intent(Intent.ACTION_WEB_SEARCH).apply {
        putExtra(SearchManager.QUERY, trimmed)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    if (safeStartActivity(context, searchIntent)) return true

    val url =
      if (trimmed.isEmpty()) {
        "https://www.bing.com"
      } else {
        "https://www.bing.com/search?q=${Uri.encode(trimmed)}"
      }
    return safeStartActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
  }

  fun launchCameraShortcut(context: Context): Boolean {
    val cameraIntent =
      Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    if (safeStartActivity(context, cameraIntent)) return true
    val fallback =
      Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return safeStartActivity(context, fallback)
  }

  fun uninstallApp(context: Context, packageName: String): Boolean {
    val intent =
      Intent(Intent.ACTION_DELETE).apply {
        data = Uri.parse("package:$packageName")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return safeStartActivity(context, intent)
  }

  fun getBatteryPercent(context: Context): Int {
    val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    val direct = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    if (direct != null && direct in 1..100) return direct

    val statusIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = statusIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = statusIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    return if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else 0
  }

  fun isCharging(context: Context): Boolean {
    val statusIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val status = statusIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    return status == BatteryManager.BATTERY_STATUS_CHARGING ||
      status == BatteryManager.BATTERY_STATUS_FULL
  }

  fun readDeviceResourceStats(context: Context): DeviceResourceStats {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    activityManager?.getMemoryInfo(memInfo)
    val ramTotal = memInfo.totalMem.coerceAtLeast(0L)
    val ramUsed = (ramTotal - memInfo.availMem).coerceAtLeast(0L)

    val statFs = StatFs(Environment.getDataDirectory().path)
    val storageTotal = statFs.totalBytes.coerceAtLeast(0L)
    val storageUsed = (storageTotal - statFs.availableBytes).coerceAtLeast(0L)

    return DeviceResourceStats(
      ramUsedBytes = ramUsed,
      ramTotalBytes = ramTotal,
      storageUsedBytes = storageUsed,
      storageTotalBytes = storageTotal,
    )
  }

  fun hasUsageAccessPermission(context: Context): Boolean {
    return try {
      val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
      val mode =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
          )
        } else {
          @Suppress("DEPRECATION")
          appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
          )
        }
      mode == AppOpsManager.MODE_ALLOWED
    } catch (_: Exception) {
      false
    }
  }

  fun openUsageAccessSettings(context: Context) {
    safeStartActivity(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
  }

  fun readTodayScreenTime(
    context: Context,
    appLabels: Map<String, String>,
  ): ScreenTimeSummary {
    if (!hasUsageAccessPermission(context)) {
      return ScreenTimeSummary(hasPermission = false)
    }
    return try {
      val usageManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
          ?: return ScreenTimeSummary(hasPermission = true)

      val calendar =
        Calendar.getInstance().apply {
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
      val startOfDay = calendar.timeInMillis
      val now = System.currentTimeMillis()

      val rawStats = usageManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
      val aggregated = mutableMapOf<String, Long>()
      rawStats?.forEach { stat ->
        val time = stat.totalTimeInForeground
        if (time > 1000L && stat.packageName != context.packageName) {
          aggregated[stat.packageName] = (aggregated[stat.packageName] ?: 0L) + time
        }
      }

      val totalMillis = aggregated.values.sum()
      val topApps =
        aggregated.entries
          .sortedByDescending { it.value }
          .take(3)
          .map { (pkg, duration) ->
            AppScreenTimeEntry(
              packageName = pkg,
              label = appLabels[pkg] ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
              durationMillis = duration,
            )
          }

      ScreenTimeSummary(
        hasPermission = true,
        totalMillis = totalMillis,
        topApps = topApps,
      )
    } catch (_: Exception) {
      ScreenTimeSummary(hasPermission = true)
    }
  }

  fun isDefaultLauncher(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
        return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
      }
    }
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolveInfo =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.resolveActivity(
          homeIntent,
          PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
      }
    return resolveInfo?.activityInfo?.packageName == context.packageName
  }

  /**
   * Returns a RoleManager request intent on Android 10+ when available and not yet held,
   * otherwise falls back to Android's Default Home Apps settings screen.
   */
  fun createDefaultHomeIntent(context: Context): Intent {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
      if (roleManager != null &&
        roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
        !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
      ) {
        return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
      }
    }
    return Intent(Settings.ACTION_HOME_SETTINGS)
  }

  fun openHomeSettingsFallback(context: Context) {
    safeStartActivity(context, Intent(Settings.ACTION_HOME_SETTINGS))
  }

  fun formatDuration(millis: Long): String {
    val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
      hours > 0L -> "${hours}h ${minutes}m"
      minutes > 0L -> "${minutes}m"
      else -> "< 1m"
    }
  }

  fun formatGigabytes(bytes: Long): String {
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return String.format(java.util.Locale.getDefault(), "%.1f GB", gb)
  }

  private fun safeStartActivity(context: Context, intent: Intent): Boolean {
    return try {
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }
}
