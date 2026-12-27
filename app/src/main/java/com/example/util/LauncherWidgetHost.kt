package com.example.util

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val APPWIDGET_HOST_ID = 1024

/**
 * Custom [AppWidgetHostView] that detects long-press gestures cleanly even when
 * the hosted RemoteViews contains interactive buttons, text, or nested containers,
 * without blocking normal taps or scrolling.
 */
class LauncherAppWidgetHostView(
  context: Context,
) : AppWidgetHostView(context) {

  var onWidgetLongPress: (() -> Unit)? = null

  private val touchSlop: Int = ViewConfiguration.get(context).scaledTouchSlop
  private val longPressTimeoutMs: Long = ViewConfiguration.getLongPressTimeout().toLong()
  private val handler = Handler(Looper.getMainLooper())
  private var downX = 0f
  private var downY = 0f
  private var hasPerformedLongPress = false

  private val longPressRunnable = Runnable {
    if (parent != null && isAttachedToWindow) {
      hasPerformedLongPress = true
      onWidgetLongPress?.invoke()
    }
  }

  override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
    if (hasPerformedLongPress && ev.actionMasked == MotionEvent.ACTION_MOVE) {
      return true
    }
    when (ev.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        hasPerformedLongPress = false
        downX = ev.x
        downY = ev.y
        postLongPressCheck()
      }

      MotionEvent.ACTION_MOVE -> {
        if (abs(ev.x - downX) > touchSlop || abs(ev.y - downY) > touchSlop) {
          cancelPendingLongPress()
        }
      }

      MotionEvent.ACTION_UP,
      MotionEvent.ACTION_CANCEL -> {
        val consumeAfterLongPress = hasPerformedLongPress
        cancelPendingLongPress()
        hasPerformedLongPress = false
        if (consumeAfterLongPress) return true
      }
    }
    return false
  }

  override fun cancelLongPress() {
    super.cancelLongPress()
    cancelPendingLongPress()
  }

  override fun onDetachedFromWindow() {
    cancelPendingLongPress()
    super.onDetachedFromWindow()
  }

  private fun postLongPressCheck() {
    handler.removeCallbacks(longPressRunnable)
    handler.postDelayed(longPressRunnable, longPressTimeoutMs)
  }

  private fun cancelPendingLongPress() {
    handler.removeCallbacks(longPressRunnable)
  }
}

private class ShashwatAppWidgetHost(
  context: Context,
  hostId: Int,
) : AppWidgetHost(context, hostId) {
  override fun onCreateView(
    context: Context,
    appWidgetId: Int,
    appWidget: AppWidgetProviderInfo?,
  ): AppWidgetHostView = LauncherAppWidgetHostView(context)
}

@Immutable
data class WidgetPickerItem(
  val providerInfo: AppWidgetProviderInfo,
  val packageName: String,
  val className: String,
  val appLabel: String,
  val widgetTitle: String,
  val previewBitmap: ImageBitmap?,
  val isIconFallback: Boolean,
  val spanCols: Int,
  val spanRows: Int,
  val minWidthDp: Int,
  val minHeightDp: Int,
)

@Immutable
data class WidgetProviderGroup(
  val packageName: String,
  val appLabel: String,
  val appIcon: ImageBitmap?,
  val widgets: List<WidgetPickerItem>,
)

/**
 * Manages the Android [AppWidgetHost] (ID 1024) and [AppWidgetManager] lifecycle
 * for Shashwat Launcher. Bound to Activity `onStart()` / `onStop()` from `MainActivity`.
 */
class LauncherWidgetHost(
  context: Context,
) {
  private val appContext = context.applicationContext
  val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
  val appWidgetHost: AppWidgetHost = ShashwatAppWidgetHost(appContext, APPWIDGET_HOST_ID)

  private var isListening = false

  fun startListening() {
    if (isListening) return
    try {
      appWidgetHost.startListening()
      isListening = true
    } catch (_: Exception) {
      isListening = false
    }
  }

  fun stopListening() {
    if (!isListening) return
    try {
      appWidgetHost.stopListening()
    } catch (_: Exception) {
      // Ignore rare dead-system exceptions during teardown
    } finally {
      isListening = false
    }
  }

  fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

  fun deleteWidgetId(appWidgetId: Int) {
    try {
      appWidgetHost.deleteAppWidgetId(appWidgetId)
    } catch (_: Exception) {
      // Safe fallback for already-freed IDs
    }
  }

  fun getProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? =
    try {
      appWidgetManager.getAppWidgetInfo(appWidgetId)
    } catch (_: Exception) {
      null
    }

  fun findProviderInfo(packageName: String, className: String): AppWidgetProviderInfo? {
    val target = ComponentName(packageName, className)
    return try {
      appWidgetManager.installedProviders.firstOrNull { it.provider == target }
    } catch (_: Exception) {
      null
    }
  }

  fun tryBindWidget(appWidgetId: Int, provider: ComponentName): Boolean =
    try {
      appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
    } catch (_: SecurityException) {
      false
    } catch (_: IllegalArgumentException) {
      false
    }

  fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent =
    Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
    }

  fun createConfigureIntent(
    context: Context,
    appWidgetId: Int,
    providerInfo: AppWidgetProviderInfo,
  ): Intent? {
    val configure = providerInfo.configure ?: return null
    val intent =
      Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
        component = configure
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
      }
    return try {
      val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
      if (resolved != null && resolved.activityInfo.exported) intent else null
    } catch (_: Exception) {
      null
    }
  }

  fun updateWidgetOptions(appWidgetId: Int, widthDp: Int, heightDp: Int) {
    try {
      val safeW = widthDp.coerceAtLeast(100)
      val safeH = heightDp.coerceAtLeast(60)
      val options =
        Bundle().apply {
          putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, safeW)
          putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, safeW)
          putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, safeH)
          putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, safeH)
        }
      appWidgetManager.updateAppWidgetOptions(appWidgetId, options)
    } catch (_: Exception) {
      // Non-fatal if widget provider ignores options
    }
  }

  fun createHostView(
    context: Context,
    appWidgetId: Int,
    providerInfo: AppWidgetProviderInfo,
    onLongPress: () -> Unit,
  ): AppWidgetHostView? =
    try {
      val view = appWidgetHost.createView(context, appWidgetId, providerInfo)
      if (view is LauncherAppWidgetHostView) {
        view.onWidgetLongPress = onLongPress
      }
      view.setAppWidget(appWidgetId, providerInfo)
      view
    } catch (_: Exception) {
      null
    }

  suspend fun loadInstalledWidgetGroups(context: Context): List<WidgetProviderGroup> =
    withContext(Dispatchers.IO) {
      val pm = context.packageManager
      val providers =
        try {
          appWidgetManager.installedProviders.orEmpty()
        } catch (_: Exception) {
          emptyList()
        }

      val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
      val appIconCache = mutableMapOf<String, ImageBitmap?>()

      providers
        .mapNotNull { info ->
          val component = info.provider ?: return@mapNotNull null
          val pkg = component.packageName
          val appInfo =
            try {
              pm.getApplicationInfo(pkg, 0)
            } catch (_: Exception) {
              null
            }
          val appLabel =
            try {
              if (appInfo != null) pm.getApplicationLabel(appInfo).toString() else pkg
            } catch (_: Exception) {
              pkg
            }
          val widgetTitle =
            try {
              info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: appLabel
            } catch (_: Exception) {
              appLabel
            }

          val rawPreview =
            try {
              info.loadPreviewImage(context, DisplayMetrics.DENSITY_DEFAULT)
            } catch (_: Exception) {
              null
            }
          val isIconFallback = rawPreview == null
          val previewDrawable =
            rawPreview
              ?: try {
                info.loadIcon(context, DisplayMetrics.DENSITY_XHIGH)
              } catch (_: Exception) {
                null
              }

          val previewBitmap =
            previewDrawable?.toBoundedImageBitmap(
              maxWidthPx = if (isIconFallback) 112 else 360,
              maxHeightPx = if (isIconFallback) 112 else 220,
            )

          val minWidthDp = max(40, (info.minWidth / density).toInt())
          val minHeightDp = max(40, (info.minHeight / density).toInt())
          // Standard Android cell sizing formula: ceil((minDp + 30) / 70)
          val spanCols = ceil((minWidthDp + 30.0) / 70.0).toInt().coerceIn(1, 5)
          val spanRows = ceil((minHeightDp + 30.0) / 70.0).toInt().coerceIn(1, 6)

          WidgetPickerItem(
            providerInfo = info,
            packageName = pkg,
            className = component.className,
            appLabel = appLabel,
            widgetTitle = widgetTitle,
            previewBitmap = previewBitmap,
            isIconFallback = isIconFallback,
            spanCols = spanCols,
            spanRows = spanRows,
            minWidthDp = minWidthDp,
            minHeightDp = minHeightDp,
          )
        }
        .groupBy { it.packageName }
        .map { (pkg, items) ->
          val icon =
            appIconCache.getOrPut(pkg) {
              try {
                pm.getApplicationIcon(pkg).toBoundedImageBitmap(maxWidthPx = 96, maxHeightPx = 96)
              } catch (_: Exception) {
                null
              }
            }
          val appLabel = items.first().appLabel
          WidgetProviderGroup(
            packageName = pkg,
            appLabel = appLabel,
            appIcon = icon,
            widgets = items.sortedBy { it.widgetTitle.lowercase() },
          )
        }
        .sortedBy { it.appLabel.lowercase() }
    }

  private fun Drawable.toBoundedImageBitmap(maxWidthPx: Int, maxHeightPx: Int): ImageBitmap? =
    try {
      val srcW = intrinsicWidth.takeIf { it > 0 } ?: maxWidthPx
      val srcH = intrinsicHeight.takeIf { it > 0 } ?: maxHeightPx
      val scale = minOf(maxWidthPx.toFloat() / srcW, maxHeightPx.toFloat() / srcH, 1f)
      val outW = max(1, (srcW * scale).toInt())
      val outH = max(1, (srcH * scale).toInt())
      val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      setBounds(0, 0, outW, outH)
      draw(canvas)
      bitmap.asImageBitmap()
    } catch (_: Exception) {
      null
    }
}
