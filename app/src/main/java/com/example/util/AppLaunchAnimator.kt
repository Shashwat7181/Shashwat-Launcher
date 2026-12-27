package com.example.util

import android.app.ActivityOptions
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import androidx.compose.ui.geometry.Rect
import com.example.R
import java.lang.ref.WeakReference

/**
 * Coordinates shared-element-style zoom/fade app launch transitions from the exact
 * tapped icon bounds with zero allocations and leak-safe WeakReference host tracking.
 * Designed and developed by Shashwat Mishra.
 */
object AppLaunchAnimator {
  private const val BOUNDS_EXPIRY_MS = 600L

  @Volatile
  private var hostViewRef: WeakReference<View>? = null

  @Volatile
  private var lastSourceBounds: Rect? = null

  @Volatile
  private var lastCapturedUptimeMs: Long = 0L

  fun registerHostView(view: View) {
    hostViewRef = WeakReference(view)
  }

  fun clearHostView(view: View) {
    if (hostViewRef?.get() === view) {
      hostViewRef = null
    }
  }

  fun captureSourceBounds(boundsInRoot: Rect?) {
    if (boundsInRoot == null || boundsInRoot.width <= 0f || boundsInRoot.height <= 0f) {
      lastSourceBounds = null
      lastCapturedUptimeMs = 0L
      return
    }
    lastSourceBounds = boundsInRoot
    lastCapturedUptimeMs = SystemClock.uptimeMillis()
  }

  fun consumeLaunchOptions(context: Context): Bundle? {
    val now = SystemClock.uptimeMillis()
    val bounds = lastSourceBounds
    val isFresh = bounds != null && (now - lastCapturedUptimeMs) in 0L..BOUNDS_EXPIRY_MS
    lastSourceBounds = null
    lastCapturedUptimeMs = 0L

    val hostView = hostViewRef?.get()?.takeIf { it.isAttachedToWindow && it.width > 0 && it.height > 0 }
    return try {
      if (isFresh && bounds != null && hostView != null) {
        val startX = bounds.left.toInt().coerceIn(0, hostView.width)
        val startY = bounds.top.toInt().coerceIn(0, hostView.height)
        val width = bounds.width.toInt().coerceAtLeast(1)
        val height = bounds.height.toInt().coerceAtLeast(1)
        ActivityOptions.makeScaleUpAnimation(hostView, startX, startY, width, height).toBundle()
      } else {
        ActivityOptions.makeCustomAnimation(
          context,
          R.anim.app_launch_enter,
          R.anim.app_launch_exit,
        ).toBundle()
      }
    } catch (_: Exception) {
      try {
        ActivityOptions.makeCustomAnimation(
          context,
          R.anim.app_launch_enter,
          R.anim.app_launch_exit,
        ).toBundle()
      } catch (_: Exception) {
        null
      }
    }
  }
}
