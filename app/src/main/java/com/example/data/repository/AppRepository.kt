package com.example.data.repository

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import com.example.data.model.AppCategory
import com.example.data.model.AppInfo
import com.example.data.model.AppUsageStat
import com.example.util.AppLaunchAnimator
import com.example.util.IconPackManager
import com.example.util.LoadedIconPack
import com.example.util.WallpaperColorExtractor
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Ultra-fast launcher app catalog repository using PackageManager launcher queries,
 * an LruCache for memory-efficient ImageBitmap icons, third-party icon pack mapping,
 * automatic PACKAGE_ADDED/REMOVED refresh broadcasts, and Recent & Frequent tracking.
 */
class AppRepository(
  private val context: Context,
  private val preferencesRepository: LauncherPreferencesRepository,
) {
  private val appContext = context.applicationContext
  private val packageManager = appContext.packageManager
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private data class CachedIcon(
    val bitmap: ImageBitmap,
    val edgeColorArgb: Long,
    val isLegacyIcon: Boolean,
    val hasIconPackOverride: Boolean,
  )

  private val iconCache =
    object : LruCache<String, CachedIcon>(ICON_CACHE_MAX_BYTES) {
      override fun sizeOf(key: String, value: CachedIcon): Int {
        return value.bitmap.asAndroidBitmap().allocationByteCount.coerceAtLeast(1)
      }
    }

  private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
  val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

  private var latestUsageStats: Map<String, AppUsageStat> = emptyMap()
  @Volatile private var hasSyncedInitialPack = false
  @Volatile private var activeIconPackPackage: String? = null
  @Volatile private var loadedIconPack: LoadedIconPack? = null
  private var isReceiverRegistered = false
  private var packageReloadJob: Job? = null

  private val packageChangeReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        val action = intent?.action ?: return
        val pkg = intent.data?.schemeSpecificPart
        if (pkg != null &&
          (action == Intent.ACTION_PACKAGE_REMOVED ||
            action == Intent.ACTION_PACKAGE_REPLACED ||
            action == Intent.ACTION_PACKAGE_CHANGED)
        ) {
          evictPackageIcons(pkg)
          if (pkg == activeIconPackPackage) {
            iconCache.evictAll()
            loadedIconPack = null
          }
        }
        packageReloadJob?.cancel()
        packageReloadJob =
          scope.launch {
            delay(350L)
            reloadApps()
          }
      }
    }

  init {
    registerPackageReceiver()
    scope.launch {
      preferencesRepository.preferencesFlow
        .map { it.appUsageStats }
        .distinctUntilChanged()
        .collect { stats ->
          latestUsageStats = stats
          val current = _apps.value
          if (current.isNotEmpty()) {
            var changed = false
            val updated =
              current.map { app ->
                val stat = stats[app.packageName]
                val nextCount = stat?.launchCount ?: 0
                val nextLast = stat?.lastOpenedMillis ?: 0L
                if (app.launchCount != nextCount || app.lastOpenedMillis != nextLast) {
                  changed = true
                  app.copy(launchCount = nextCount, lastOpenedMillis = nextLast)
                } else {
                  app
                }
              }
            if (changed) {
              _apps.value = updated
            }
          }
        }
    }

    scope.launch {
      preferencesRepository.preferencesFlow
        .map { it.selectedIconPackPackage }
        .distinctUntilChanged()
        .collect { nextPack ->
          val changed = nextPack != activeIconPackPackage
          activeIconPackPackage = nextPack
          if (!hasSyncedInitialPack) {
            hasSyncedInitialPack = true
            if (_apps.value.isEmpty() || changed) {
              reloadApps()
            }
          } else if (changed) {
            loadedIconPack = null
            iconCache.evictAll()
            reloadApps()
          }
        }
    }
  }

  suspend fun reloadApps() =
    withContext(Dispatchers.IO) {
      if (!hasSyncedInitialPack) {
        activeIconPackPackage =
          try {
            preferencesRepository.preferencesFlow.first().selectedIconPackPackage
          } catch (_: Exception) {
            null
          }
        hasSyncedInitialPack = true
      }

      val packPkg = activeIconPackPackage
      val currentPack: LoadedIconPack? =
        if (!packPkg.isNullOrBlank()) {
          val existing = loadedIconPack
          if (existing != null && existing.packageName == packPkg) {
            existing
          } else {
            IconPackManager.loadIconPack(appContext, packPkg).also { loadedIconPack = it }
          }
        } else {
          loadedIconPack = null
          null
        }

      val dayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
      val launcherIntent =
        Intent(Intent.ACTION_MAIN).apply {
          addCategory(Intent.CATEGORY_LAUNCHER)
        }

      val resolved: List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          packageManager.queryIntentActivities(
            launcherIntent,
            PackageManager.ResolveInfoFlags.of(0L),
          )
        } else {
          @Suppress("DEPRECATION")
          packageManager.queryIntentActivities(launcherIntent, 0)
        }

      val pixelBuffer = IntArray(ICON_BITMAP_SIZE_PX * ICON_BITMAP_SIZE_PX)
      val cachePrefix = packPkg ?: "builtin"
      val loaded =
        resolved
          .mapNotNull { info ->
            val activityInfo = info.activityInfo ?: return@mapNotNull null
            val pkgName = activityInfo.packageName ?: return@mapNotNull null
            if (pkgName == appContext.packageName) return@mapNotNull null

            val activityName = activityInfo.name ?: return@mapNotNull null
            val cacheKey = "$cachePrefix|$pkgName/$activityName"
            val label =
              try {
                info.loadLabel(packageManager).toString().trim().ifEmpty { pkgName }
              } catch (_: Exception) {
                pkgName
              }

            val cachedIcon =
              iconCache.get(cacheKey)
                ?: try {
                  val packDrawable = currentPack?.resolveDrawable(pkgName, activityName, dayOfMonth)
                  val hasOverride = packDrawable != null
                  val drawable = packDrawable ?: info.loadIcon(packageManager)
                  val loadedIcon =
                    buildCachedIcon(
                      drawable = drawable,
                      sizePx = ICON_BITMAP_SIZE_PX,
                      pixelBuffer = pixelBuffer,
                      hasIconPackOverride = hasOverride,
                    )
                  iconCache.put(cacheKey, loadedIcon)
                  loadedIcon
                } catch (_: Exception) {
                  null
                }

            val appInfoObj = activityInfo.applicationInfo
            val appFlags = appInfoObj?.flags ?: 0
            val isSystem = (appFlags and ApplicationInfo.FLAG_SYSTEM) != 0
            val category = resolveCategory(appInfoObj, pkgName, isSystem)
            val stat = latestUsageStats[pkgName]

            AppInfo(
              packageName = pkgName,
              activityName = activityName,
              label = label,
              icon = cachedIcon?.bitmap,
              edgeColorArgb = cachedIcon?.edgeColorArgb,
              isLegacyIcon = cachedIcon?.isLegacyIcon ?: false,
              hasIconPackOverride = cachedIcon?.hasIconPackOverride ?: false,
              isSystemApp = isSystem,
              category = category,
              launchCount = stat?.launchCount ?: 0,
              lastOpenedMillis = stat?.lastOpenedMillis ?: 0L,
            )
          }
          .distinctBy { it.uniqueKey }
          .sortedBy { it.label.lowercase() }

      _apps.value = loaded
    }

  /**
   * Launches the selected app via explicit component intent and records usage stats
   * asynchronously in DataStore for Recent & Frequent app ranking.
   */
  fun launchApp(appInfo: AppInfo): Boolean {
    val options = AppLaunchAnimator.consumeLaunchOptions(appContext)
    return try {
      val launchIntent =
        Intent(Intent.ACTION_MAIN).apply {
          addCategory(Intent.CATEGORY_LAUNCHER)
          component = ComponentName(appInfo.packageName, appInfo.activityName)
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
      appContext.startActivity(launchIntent, options)
      scope.launch { preferencesRepository.recordAppLaunch(appInfo.packageName) }
      true
    } catch (_: Exception) {
      try {
        val fallback = packageManager.getLaunchIntentForPackage(appInfo.packageName)
        if (fallback != null) {
          fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          appContext.startActivity(fallback, options)
          scope.launch { preferencesRepository.recordAppLaunch(appInfo.packageName) }
          true
        } else {
          false
        }
      } catch (_: Exception) {
        false
      }
    }
  }

  fun launchAppByPackage(packageName: String): Boolean {
    val target = _apps.value.firstOrNull { it.packageName == packageName }
    if (target != null) return launchApp(target)

    val options = AppLaunchAnimator.consumeLaunchOptions(appContext)
    return try {
      val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      appContext.startActivity(intent, options)
      scope.launch { preferencesRepository.recordAppLaunch(packageName) }
      true
    } catch (_: Exception) {
      false
    }
  }

  fun getRecentApps(allApps: List<AppInfo>, hiddenApps: Set<String>, limit: Int = 5): List<AppInfo> =
    allApps
      .asSequence()
      .filter { it.packageName !in hiddenApps && it.lastOpenedMillis > 0L }
      .sortedByDescending { it.lastOpenedMillis }
      .take(limit)
      .toList()

  fun getFrequentApps(allApps: List<AppInfo>, hiddenApps: Set<String>, limit: Int = 5): List<AppInfo> =
    allApps
      .asSequence()
      .filter { it.packageName !in hiddenApps && it.launchCount > 0 }
      .sortedWith(compareByDescending<AppInfo> { it.launchCount }.thenByDescending { it.lastOpenedMillis })
      .take(limit)
      .toList()

  fun openAppInfoSettings(packageName: String): Boolean {
    return try {
      val intent =
        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
          data = android.net.Uri.fromParts("package", packageName, null)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      appContext.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }

  fun dispose() {
    if (isReceiverRegistered) {
      try {
        appContext.unregisterReceiver(packageChangeReceiver)
      } catch (_: IllegalArgumentException) {
        // Already unregistered.
      }
      isReceiverRegistered = false
    }
    iconCache.evictAll()
    scope.cancel()
  }

  private fun registerPackageReceiver() {
    if (isReceiverRegistered) return
    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_PACKAGE_ADDED)
        addAction(Intent.ACTION_PACKAGE_REMOVED)
        addAction(Intent.ACTION_PACKAGE_CHANGED)
        addAction(Intent.ACTION_PACKAGE_REPLACED)
        addDataScheme("package")
      }
    ContextCompat.registerReceiver(
      appContext,
      packageChangeReceiver,
      filter,
      ContextCompat.RECEIVER_EXPORTED,
    )
    isReceiverRegistered = true
  }

  private fun evictPackageIcons(packageName: String) {
    val needle = "|$packageName/"
    val snapshotKeys = iconCache.snapshot().keys
    snapshotKeys.filter { it.contains(needle) || it.startsWith("$packageName/") }.forEach { iconCache.remove(it) }
  }

  private fun buildCachedIcon(
    drawable: Drawable,
    sizePx: Int,
    pixelBuffer: IntArray,
    hasIconPackOverride: Boolean = false,
  ): CachedIcon {
    val tempArgb = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(tempArgb)
    val isAdaptive =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
        val bg = drawable.background
        val fg = drawable.foreground
        if (bg != null || fg != null) {
          bg?.let {
            val prev = it.copyBounds()
            it.setBounds(0, 0, sizePx, sizePx)
            it.draw(canvas)
            it.bounds = prev
          }
          fg?.let {
            val prev = it.copyBounds()
            it.setBounds(0, 0, sizePx, sizePx)
            it.draw(canvas)
            it.bounds = prev
          }
          true
        } else {
          val previousBounds = drawable.copyBounds()
          drawable.setBounds(0, 0, sizePx, sizePx)
          drawable.draw(canvas)
          drawable.bounds = previousBounds
          false
        }
      } else {
        val previousBounds = drawable.copyBounds()
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        drawable.bounds = previousBounds
        false
      }

    val (transparentEdge, edgeColor) = WallpaperColorExtractor.analyzeIconEdge(tempArgb)
    val hasTransparency = hasAnyTransparentPixel(tempArgb, pixelBuffer)
    val finalBitmap =
      if (!hasTransparency) {
        val rgb565 = tempArgb.copy(Bitmap.Config.RGB_565, false)
        if (rgb565 != null) {
          tempArgb.recycle()
          rgb565
        } else {
          tempArgb
        }
      } else {
        tempArgb
      }

    val isLegacy = if (isAdaptive) false else transparentEdge
    return CachedIcon(
      bitmap = finalBitmap.asImageBitmap(),
      edgeColorArgb = edgeColor,
      isLegacyIcon = isLegacy,
      hasIconPackOverride = hasIconPackOverride,
    )
  }

  private fun hasAnyTransparentPixel(bitmap: Bitmap, pixelBuffer: IntArray): Boolean {
    val width = bitmap.width
    val height = bitmap.height
    val count = width * height
    val pixels = if (pixelBuffer.size >= count) pixelBuffer else IntArray(count)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    for (i in 0 until count) {
      if ((pixels[i] ushr 24) < 0xFF) return true
    }
    return false
  }

  private fun resolveCategory(
    applicationInfo: ApplicationInfo?,
    packageName: String,
    isSystem: Boolean,
  ): AppCategory {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && applicationInfo != null) {
      when (applicationInfo.category) {
        ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
        ApplicationInfo.CATEGORY_AUDIO,
        ApplicationInfo.CATEGORY_VIDEO,
        ApplicationInfo.CATEGORY_IMAGE,
        ApplicationInfo.CATEGORY_GAME -> return AppCategory.MEDIA
        ApplicationInfo.CATEGORY_PRODUCTIVITY,
        ApplicationInfo.CATEGORY_NEWS -> return AppCategory.STUDY_TOOLS
      }
    }

    val lowerPkg = packageName.lowercase()
    return when {
      listOf("whatsapp", "instagram", "telegram", "snapchat", "facebook", "twitter", "discord", "messaging", "mms", "dialer", "phone", "contacts", "signal").any { lowerPkg.contains(it) } ->
        AppCategory.SOCIAL
      listOf("youtube", "spotify", "music", "gallery", "photos", "camera", "netflix", "video", "player", "media", "vlc").any { lowerPkg.contains(it) } ->
        AppCategory.MEDIA
      isSystem && listOf("settings", "android.providers", "packageinstaller", "systemui", "gms", "vending", "telecom", "bluetooth", "wifi", "clock", "deskclock", "files", "documentsui").any { lowerPkg.contains(it) } ->
        AppCategory.SYSTEM
      isSystem -> AppCategory.SYSTEM
      else -> AppCategory.STUDY_TOOLS
    }
  }

  companion object {
    private const val ICON_BITMAP_SIZE_PX = 96
    private const val ICON_CACHE_MAX_BYTES = 6 * 1024 * 1024 // 6 MB cap for low-RAM devices
  }
}
