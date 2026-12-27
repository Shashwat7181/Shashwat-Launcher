package com.example.util

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.util.DisplayMetrics
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.model.AppShortcutItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface ShortcutQueryResult {
  data class Success(val shortcuts: List<AppShortcutItem>) : ShortcutQueryResult
  data object RequiresDefaultLauncher : ShortcutQueryResult
  data object Empty : ShortcutQueryResult
}

/**
 * Safe wrapper around [LauncherApps] shortcut queries and launching.
 * Handles Android API 25+ guards and SecurityException/IllegalStateException cleanly
 * when Shashwat Launcher is not yet set as the device's default Home app.
 */
object LauncherShortcutHelper {
  private const val MAX_SHORTCUTS = 4
  private const val SHORTCUT_ICON_SIZE_PX = 96

  suspend fun queryShortcutsForPackage(
    context: Context,
    packageName: String,
    maxCount: Int = MAX_SHORTCUTS,
  ): ShortcutQueryResult =
    withContext(Dispatchers.IO) {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
        return@withContext ShortcutQueryResult.Empty
      }
      val launcherApps =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
          ?: return@withContext ShortcutQueryResult.Empty

      try {
        if (!launcherApps.hasShortcutHostPermission()) {
          return@withContext ShortcutQueryResult.RequiresDefaultLauncher
        }

        val query =
          LauncherApps.ShortcutQuery().apply {
            setQueryFlags(
              LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
            setPackage(packageName)
          }

        val rawShortcuts =
          launcherApps.getShortcuts(query, Process.myUserHandle()).orEmpty()
        if (rawShortcuts.isEmpty()) {
          return@withContext ShortcutQueryResult.Empty
        }

        val ordered =
          rawShortcuts
            .sortedWith(
              compareByDescending<android.content.pm.ShortcutInfo> { it.isDynamic }
                .thenBy { it.rank }
            )
            .take(maxCount.coerceIn(1, 8))

        val items =
          ordered.map { info ->
            val label =
              (info.shortLabel?.toString() ?: info.longLabel?.toString() ?: "Shortcut")
                .trim()
                .ifBlank { "Shortcut" }
            val icon =
              try {
                val drawable =
                  launcherApps.getShortcutIconDrawable(info, DisplayMetrics.DENSITY_XHIGH)
                drawable?.let { drawableToBoundedBitmap(it, SHORTCUT_ICON_SIZE_PX) }
              } catch (_: Exception) {
                null
              }
            AppShortcutItem(
              packageName = info.`package`,
              shortcutId = info.id,
              label = label,
              icon = icon,
            )
          }

        if (items.isEmpty()) ShortcutQueryResult.Empty else ShortcutQueryResult.Success(items)
      } catch (_: SecurityException) {
        ShortcutQueryResult.RequiresDefaultLauncher
      } catch (_: IllegalStateException) {
        ShortcutQueryResult.RequiresDefaultLauncher
      } catch (_: Exception) {
        ShortcutQueryResult.Empty
      }
    }

  suspend fun loadPinnedShortcutIcon(
    context: Context,
    packageName: String,
    shortcutId: String,
  ): ImageBitmap? =
    withContext(Dispatchers.IO) {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext null
      val launcherApps =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
          ?: return@withContext null
      try {
        if (!launcherApps.hasShortcutHostPermission()) return@withContext null
        val query =
          LauncherApps.ShortcutQuery().apply {
            setQueryFlags(
              LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
            setPackage(packageName)
            setShortcutIds(listOf(shortcutId))
          }
        val info = launcherApps.getShortcuts(query, Process.myUserHandle())?.firstOrNull()
          ?: return@withContext null
        val drawable = launcherApps.getShortcutIconDrawable(info, DisplayMetrics.DENSITY_XHIGH)
        drawable?.let { drawableToBoundedBitmap(it, SHORTCUT_ICON_SIZE_PX) }
      } catch (_: Exception) {
        null
      }
    }

  fun startShortcut(
    context: Context,
    packageName: String,
    shortcutId: String,
    sourceBounds: Rect? = null,
  ): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
    val launcherApps =
      context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        ?: return false
    return try {
      launcherApps.startShortcut(
        packageName,
        shortcutId,
        sourceBounds,
        null,
        Process.myUserHandle(),
      )
      true
    } catch (_: SecurityException) {
      false
    } catch (_: IllegalStateException) {
      false
    } catch (_: Exception) {
      false
    }
  }

  private fun drawableToBoundedBitmap(drawable: Drawable, sizePx: Int): ImageBitmap {
    val size = sizePx.coerceIn(48, 128)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val prev = drawable.copyBounds()
    drawable.setBounds(0, 0, size, size)
    drawable.draw(canvas)
    drawable.bounds = prev
    return bitmap.asImageBitmap()
  }
}
