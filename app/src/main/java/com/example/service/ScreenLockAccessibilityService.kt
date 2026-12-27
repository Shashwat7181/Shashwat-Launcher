package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager

/**
 * Minimal-scope accessibility service dedicated exclusively to locking the screen
 * on double-tap gestures from Shashwat Launcher (API 28+).
 *
 * Strictly enforces canRetrieveWindowContent = false in XML metadata and never
 * inspects window contents or tracks user interactions.
 */
class ScreenLockAccessibilityService : AccessibilityService() {

  override fun onServiceConnected() {
    super.onServiceConnected()
    serviceInfo =
      serviceInfo?.apply {
        flags = flags or AccessibilityServiceInfo.DEFAULT
      }
    activeInstance = this
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    // Intentionally unused: this service never reads window content or tracks user activity.
  }

  override fun onInterrupt() {
    // No ongoing accessibility feedback or gestures to cancel.
  }

  override fun onDestroy() {
    if (activeInstance === this) {
      activeInstance = null
    }
    super.onDestroy()
  }

  fun performLockScreen(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
    } else {
      false
    }
  }

  companion object {
    @Volatile
    private var activeInstance: ScreenLockAccessibilityService? = null

    /**
     * Requests Android to lock the screen immediately using GLOBAL_ACTION_LOCK_SCREEN.
     * Returns true if the system accepted the lock request, false if the service is
     * disabled or the device is below Android 9 (API 28).
     */
    fun lockScreenNow(): Boolean = activeInstance?.performLockScreen() ?: false

    /**
     * Checks live system status to determine whether [ScreenLockAccessibilityService]
     * is currently enabled by the user in Android Accessibility Settings.
     */
    fun isAccessibilityServiceEnabled(context: Context): Boolean {
      if (activeInstance != null) return true

      val expectedComponent = ComponentName(context, ScreenLockAccessibilityService::class.java)
      val expectedFlattened = expectedComponent.flattenToString()

      val manager =
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
      val enabledServices =
        manager?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
      if (enabledServices != null) {
        for (info in enabledServices) {
          val service = info.resolveInfo?.serviceInfo ?: continue
          if (service.packageName == context.packageName &&
            service.name == ScreenLockAccessibilityService::class.java.name
          ) {
            return true
          }
        }
      }

      val settingValue =
        try {
          Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
          )
        } catch (_: SecurityException) {
          null
        } ?: return false

      val splitter = TextUtils.SimpleStringSplitter(':')
      splitter.setString(settingValue)
      while (splitter.hasNext()) {
        val componentNameString = splitter.next()
        if (componentNameString.equals(expectedFlattened, ignoreCase = true) ||
          componentNameString.equals(
            expectedComponent.flattenToShortString(),
            ignoreCase = true,
          )
        ) {
          return true
        }
      }
      return false
    }

    /** Creates an intent routing directly to Android's Accessibility Settings screen. */
    fun openAccessibilitySettingsIntent(): Intent =
      Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
  }
}
