package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

@Immutable
data class InstalledIconPack(
  val packageName: String,
  val label: String,
  val icon: ImageBitmap? = null,
)

/**
 * Parsed third-party icon pack lookup table supporting ADW, Nova, Apex, Lawnicons,
 * One UI, OxygenOS, and Pixel icon packs via `res/xml/appfilter` or `assets/appfilter.xml`.
 */
class LoadedIconPack(
  val packageName: String,
  private val packResources: Resources,
  private val componentDrawables: Map<String, String>,
  private val packageDrawables: Map<String, String>,
  private val calendarPrefixes: Map<String, String>,
) {
  fun resolveDrawable(
    targetPackageName: String,
    targetActivityName: String,
    dayOfMonth: Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
  ): Drawable? {
    val fullActivity =
      if (targetActivityName.startsWith(".")) {
        "$targetPackageName$targetActivityName"
      } else {
        targetActivityName
      }
    val exactKey = "$targetPackageName/$fullActivity"
    val rawKey = "$targetPackageName/$targetActivityName"

    val calendarPrefix = calendarPrefixes[exactKey] ?: calendarPrefixes[rawKey]
    if (!calendarPrefix.isNullOrBlank()) {
      loadDrawableByName("$calendarPrefix$dayOfMonth")?.let { return it }
    }

    val drawableName =
      componentDrawables[exactKey]
        ?: componentDrawables[rawKey]
        ?: packageDrawables[targetPackageName]
        ?: return null

    return loadDrawableByName(drawableName)
  }

  private fun loadDrawableByName(rawName: String): Drawable? {
    val cleanName =
      rawName
        .trim()
        .removePrefix("@drawable/")
        .removePrefix("@mipmap/")
        .substringBeforeLast('.')
        .ifBlank { return null }

    var resId = packResources.getIdentifier(cleanName, "drawable", packageName)
    if (resId == 0) {
      resId = packResources.getIdentifier(cleanName, "mipmap", packageName)
    }
    if (resId == 0) return null
    return try {
      ResourcesCompat.getDrawable(packResources, resId, null)
    } catch (_: Exception) {
      null
    }
  }
}

object IconPackManager {
  private val ICON_PACK_ACTIONS =
    listOf(
      "org.adw.launcher.THEMES",
      "com.novalauncher.THEME",
      "com.anddoes.launcher.THEME",
      "com.teslacoilsw.launcher.THEME",
      "com.gau.go.launcherex.theme",
      "org.adw.launcher.icons.ACTION_PICK_ICON",
      "com.dlto.atom.launcher.THEME",
      "com.lge.launcher2.THEME",
    )

  suspend fun queryInstalledIconPacks(context: Context): List<InstalledIconPack> =
    withContext(Dispatchers.IO) {
      val appCtx = context.applicationContext
      val pm = appCtx.packageManager
      val ownPkg = appCtx.packageName
      val discovered = linkedMapOf<String, InstalledIconPack>()

      for (action in ICON_PACK_ACTIONS) {
        val intent =
          Intent(action).apply {
            if (
              action == "org.adw.launcher.THEMES" ||
                action == "com.novalauncher.THEME" ||
                action == "com.anddoes.launcher.THEME"
            ) {
              addCategory(Intent.CATEGORY_DEFAULT)
            }
          }
        val matches =
          try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
              @Suppress("DEPRECATION")
              pm.queryIntentActivities(intent, 0)
            }
          } catch (_: Exception) {
            emptyList()
          }

        for (resolveInfo in matches) {
          val pkg = resolveInfo.activityInfo?.packageName ?: continue
          if (pkg == ownPkg || discovered.containsKey(pkg)) continue

          val label =
            try {
              val appInfo =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                  @Suppress("DEPRECATION")
                  pm.getApplicationInfo(pkg, 0)
                }
              pm.getApplicationLabel(appInfo).toString().trim().ifEmpty {
                resolveInfo.loadLabel(pm).toString().trim().ifEmpty { pkg }
              }
            } catch (_: Exception) {
              pkg
            }

          val previewIcon =
            try {
              val drawable = resolveInfo.loadIcon(pm)
              drawableToPreviewBitmap(drawable, 96)
            } catch (_: Exception) {
              null
            }

          discovered[pkg] =
            InstalledIconPack(
              packageName = pkg,
              label = label,
              icon = previewIcon,
            )
        }
      }

      discovered.values.sortedBy { it.label.lowercase() }
    }

  suspend fun loadIconPack(context: Context, packPackageName: String): LoadedIconPack? =
    withContext(Dispatchers.IO) {
      val pm = context.applicationContext.packageManager
      val packResources =
        try {
          pm.getResourcesForApplication(packPackageName)
        } catch (_: Exception) {
          return@withContext null
        }

      val componentDrawables = HashMap<String, String>(512)
      val packageDrawables = HashMap<String, String>(256)
      val calendarPrefixes = HashMap<String, String>(16)

      var parsed = false
      val xmlResId = packResources.getIdentifier("appfilter", "xml", packPackageName)
      if (xmlResId != 0) {
        try {
          packResources.getXml(xmlResId).use { parser ->
            parseAppFilterXml(parser, componentDrawables, packageDrawables, calendarPrefixes)
            parsed = true
          }
        } catch (_: Exception) {
          parsed = false
        }
      }

      if (!parsed) {
        try {
          packResources.assets.open("appfilter.xml").use { inputStream ->
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(inputStream, Charsets.UTF_8.name())
            parseAppFilterXml(parser, componentDrawables, packageDrawables, calendarPrefixes)
            parsed = true
          }
        } catch (_: Exception) {
          // Some icon packs ship res/raw/appfilter.xml instead
        }
      }

      if (!parsed) {
        val rawResId = packResources.getIdentifier("appfilter", "raw", packPackageName)
        if (rawResId != 0) {
          try {
            packResources.openRawResource(rawResId).use { inputStream ->
              val factory = XmlPullParserFactory.newInstance()
              val parser = factory.newPullParser()
              parser.setInput(inputStream, Charsets.UTF_8.name())
              parseAppFilterXml(parser, componentDrawables, packageDrawables, calendarPrefixes)
            }
          } catch (_: Exception) {
            // Best-effort fallback
          }
        }
      }

      LoadedIconPack(
        packageName = packPackageName,
        packResources = packResources,
        componentDrawables = componentDrawables,
        packageDrawables = packageDrawables,
        calendarPrefixes = calendarPrefixes,
      )
    }

  private fun parseAppFilterXml(
    parser: XmlPullParser,
    componentDrawables: MutableMap<String, String>,
    packageDrawables: MutableMap<String, String>,
    calendarPrefixes: MutableMap<String, String>,
  ) {
    var eventType = parser.eventType
    while (eventType != XmlPullParser.END_DOCUMENT) {
      if (eventType == XmlPullParser.START_TAG) {
        val tagName = parser.name?.lowercase()
        when (tagName) {
          "item" -> {
            val componentRaw = parser.getAttributeValue(null, "component")
            val drawableRaw = parser.getAttributeValue(null, "drawable")
            if (!componentRaw.isNullOrBlank() && !drawableRaw.isNullOrBlank()) {
              registerComponentMapping(
                componentRaw = componentRaw,
                value = drawableRaw.trim(),
                componentMap = componentDrawables,
                packageMap = packageDrawables,
              )
            }
          }
          "calendar" -> {
            val componentRaw = parser.getAttributeValue(null, "component")
            val prefixRaw = parser.getAttributeValue(null, "prefix")
            if (!componentRaw.isNullOrBlank() && !prefixRaw.isNullOrBlank()) {
              registerComponentMapping(
                componentRaw = componentRaw,
                value = prefixRaw.trim(),
                componentMap = calendarPrefixes,
                packageMap = null,
              )
            }
          }
        }
      }
      eventType = parser.next()
    }
  }

  private fun registerComponentMapping(
    componentRaw: String,
    value: String,
    componentMap: MutableMap<String, String>,
    packageMap: MutableMap<String, String>?,
  ) {
    val start = componentRaw.indexOf('{')
    val end = componentRaw.lastIndexOf('}')
    val inner =
      if (start >= 0 && end > start) {
        componentRaw.substring(start + 1, end).trim()
      } else {
        componentRaw.trim()
      }
    if (inner.isEmpty()) return

    val slashIdx = inner.indexOf('/')
    if (slashIdx > 0 && slashIdx < inner.lastIndex) {
      val pkg = inner.substring(0, slashIdx).trim()
      val cls = inner.substring(slashIdx + 1).trim()
      val fullCls = if (cls.startsWith(".")) "$pkg$cls" else cls
      componentMap["$pkg/$fullCls"] = value
      if (cls != fullCls) {
        componentMap["$pkg/$cls"] = value
      }
      if (packageMap != null && !packageMap.containsKey(pkg)) {
        packageMap[pkg] = value
      }
    } else if (packageMap != null) {
      packageMap[inner] = value
    }
  }

  private fun drawableToPreviewBitmap(drawable: Drawable, sizePx: Int): ImageBitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
      drawable.background?.let { bg ->
        val prev = bg.copyBounds()
        bg.setBounds(0, 0, sizePx, sizePx)
        bg.draw(canvas)
        bg.bounds = prev
      }
      drawable.foreground?.let { fg ->
        val prev = fg.copyBounds()
        fg.setBounds(0, 0, sizePx, sizePx)
        fg.draw(canvas)
        fg.bounds = prev
      }
    } else {
      val prev = drawable.copyBounds()
      drawable.setBounds(0, 0, sizePx, sizePx)
      drawable.draw(canvas)
      drawable.bounds = prev
    }
    return bmp.asImageBitmap()
  }
}
