package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.text.TextUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional, lightweight NotificationListenerService providing unread Fluent accent dots
 * on app icons. Never persists or transmits notification text/content.
 */
class LauncherNotificationListenerService : NotificationListenerService() {

  override fun onListenerConnected() {
    super.onListenerConnected()
    refreshCounts()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    refreshCounts()
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    refreshCounts()
  }

  override fun onListenerDisconnected() {
    _unreadCounts.value = emptyMap()
    super.onListenerDisconnected()
  }

  private fun refreshCounts() {
    val active =
      try {
        activeNotifications
      } catch (_: SecurityException) {
        null
      } ?: return

    val counts = mutableMapOf<String, Int>()
    for (sbn in active) {
      val notification = sbn.notification ?: continue
      val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
      val isOngoing = sbn.isOngoing || (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
      if (isGroupSummary || isOngoing) continue

      val pkg = sbn.packageName ?: continue
      if (pkg == packageName) continue
      counts[pkg] = (counts[pkg] ?: 0) + 1
    }
    _unreadCounts.value = counts
  }

  companion object {
    private val _unreadCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val unreadCounts: StateFlow<Map<String, Int>> = _unreadCounts.asStateFlow()

    fun isEnabled(context: Context): Boolean {
      val component = ComponentName(context, LauncherNotificationListenerService::class.java)
      val flat = component.flattenToString()
      val enabled =
        try {
          Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        } catch (_: SecurityException) {
          null
        } ?: return false

      val splitter = TextUtils.SimpleStringSplitter(':')
      splitter.setString(enabled)
      while (splitter.hasNext()) {
        val next = splitter.next()
        if (next.equals(flat, ignoreCase = true) ||
          next.equals(component.flattenToShortString(), ignoreCase = true)
        ) {
          return true
        }
      }
      return false
    }

    fun openSettingsIntent(): Intent =
      Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
  }
}
