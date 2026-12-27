package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import java.io.File
import kotlin.math.abs

/**
 * Lightweight, zero-dependency dominant color extractor for wallpapers and app icon edges.
 * Runs off the main thread on tiny downsampled bitmaps to keep memory usage ultra-low.
 */
object WallpaperColorExtractor {

  /**
   * Samples a downscaled 32x32 representation of [file] and returns a vibrant ARGB seed color,
   * prioritizing saturated mid-luminance pixels while falling back cleanly for monochrome images.
   */
  fun extractDominantColor(file: File): Long? {
    if (!file.exists() || file.length() <= 0L) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > 128 && bounds.outHeight / sampleSize > 128) {
      sampleSize *= 2
    }

    val decodeOptions =
      BitmapFactory.Options().apply {
        inSampleSize = sampleSize.coerceAtLeast(1)
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
    val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOptions) ?: return null
    val small =
      try {
        if (decoded.width > 32 || decoded.height > 32) {
          Bitmap.createScaledBitmap(decoded, 32, 32, true)
        } else {
          decoded
        }
      } catch (_: Exception) {
        decoded
      }

    return try {
      extractVibrantSeedFromBitmap(small)
    } finally {
      if (small !== decoded && !small.isRecycled) small.recycle()
      if (!decoded.isRecycled) decoded.recycle()
    }
  }

  private fun extractVibrantSeedFromBitmap(bitmap: Bitmap): Long? {
    // 24 hue buckets (15 degrees each) for vibrant color voting
    val bucketWeight = FloatArray(24)
    val bucketR = FloatArray(24)
    val bucketG = FloatArray(24)
    val bucketB = FloatArray(24)

    var fallbackR = 0L
    var fallbackG = 0L
    var fallbackB = 0L
    var fallbackCount = 0

    val hsv = FloatArray(3)
    val w = bitmap.width
    val h = bitmap.height

    for (y in 0 until h) {
      for (x in 0 until w) {
        val pixel = bitmap.getPixel(x, y)
        val a = AndroidColor.alpha(pixel)
        if (a < 180) continue

        val r = AndroidColor.red(pixel)
        val g = AndroidColor.green(pixel)
        val b = AndroidColor.blue(pixel)

        fallbackR += r
        fallbackG += g
        fallbackB += b
        fallbackCount++

        AndroidColor.RGBToHSV(r, g, b, hsv)
        val sat = hsv[1]
        val value = hsv[2]

        // Favor vibrant, balanced pixels over near-black or washed-out highlights
        if (sat >= 0.22f && value in 0.20f..0.92f) {
          val bucket = ((hsv[0] / 360f) * 24f).toInt().coerceIn(0, 23)
          val vibrancyScore = sat * sat * (1f - abs(value - 0.62f) * 0.85f)
          bucketWeight[bucket] += vibrancyScore
          bucketR[bucket] += r * vibrancyScore
          bucketG[bucket] += g * vibrancyScore
          bucketB[bucket] += b * vibrancyScore
        }
      }
    }

    var bestBucket = -1
    var bestWeight = 0f
    for (i in bucketWeight.indices) {
      if (bucketWeight[i] > bestWeight) {
        bestWeight = bucketWeight[i]
        bestBucket = i
      }
    }

    if (bestBucket >= 0 && bestWeight > 0.5f) {
      val r = (bucketR[bestBucket] / bestWeight).toInt().coerceIn(0, 255)
      val g = (bucketG[bestBucket] / bestWeight).toInt().coerceIn(0, 255)
      val b = (bucketB[bestBucket] / bestWeight).toInt().coerceIn(0, 255)
      return (0xFF000000L or ((r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()))
    }

    if (fallbackCount == 0) return null
    val avgR = (fallbackR / fallbackCount).toInt().coerceIn(0, 255)
    val avgG = (fallbackG / fallbackCount).toInt().coerceIn(0, 255)
    val avgB = (fallbackB / fallbackCount).toInt().coerceIn(0, 255)
    return (0xFF000000L or ((avgR.toLong() shl 16) or (avgG.toLong() shl 8) or avgB.toLong()))
  }

  /**
   * Computes a clean container background tint from the outer perimeter of an icon bitmap,
   * returning both whether the icon appears legacy/non-adaptive (transparent outer ring)
   * and the blended ARGB fill color so legacy icons never sit inside stark white boxes.
   */
  fun analyzeIconEdge(bitmap: Bitmap): Pair<Boolean, Long> {
    val w = bitmap.width
    val h = bitmap.height
    if (w < 8 || h < 8) return false to 0xFF1F2A3AL

    val cornerInset = (minOf(w, h) * 0.08f).toInt().coerceAtLeast(1)
    val corners =
      intArrayOf(
        bitmap.getPixel(cornerInset, cornerInset),
        bitmap.getPixel(w - 1 - cornerInset, cornerInset),
        bitmap.getPixel(cornerInset, h - 1 - cornerInset),
        bitmap.getPixel(w - 1 - cornerInset, h - 1 - cornerInset),
      )
    val transparentCorners = corners.count { AndroidColor.alpha(it) < 200 }
    val isLegacy = transparentCorners >= 2

    var edgeR = 0L
    var edgeG = 0L
    var edgeB = 0L
    var edgeCount = 0

    var bodyR = 0L
    var bodyG = 0L
    var bodyB = 0L
    var bodyCount = 0

    val stepX = (w / 16).coerceAtLeast(1)
    val stepY = (h / 16).coerceAtLeast(1)
    val band = (minOf(w, h) * 0.18f).toInt().coerceAtLeast(2)

    var y = 0
    while (y < h) {
      var x = 0
      while (x < w) {
        val px = bitmap.getPixel(x, y)
        val alpha = AndroidColor.alpha(px)
        if (alpha >= 200) {
          val r = AndroidColor.red(px)
          val g = AndroidColor.green(px)
          val b = AndroidColor.blue(px)
          val onEdge = x < band || x >= w - band || y < band || y >= h - band
          if (onEdge) {
            edgeR += r
            edgeG += g
            edgeB += b
            edgeCount++
          } else {
            bodyR += r
            bodyG += g
            bodyB += b
            bodyCount++
          }
        }
        x += stepX
      }
      y += stepY
    }

    val finalR: Int
    val finalG: Int
    val finalB: Int
    if (edgeCount >= 4) {
      finalR = (edgeR / edgeCount).toInt().coerceIn(0, 255)
      finalG = (edgeG / edgeCount).toInt().coerceIn(0, 255)
      finalB = (edgeB / edgeCount).toInt().coerceIn(0, 255)
    } else if (bodyCount > 0) {
      // Soften the sampled body color slightly so foreground glyphs pop cleanly
      val hsv = FloatArray(3)
      AndroidColor.RGBToHSV(
        (bodyR / bodyCount).toInt().coerceIn(0, 255),
        (bodyG / bodyCount).toInt().coerceIn(0, 255),
        (bodyB / bodyCount).toInt().coerceIn(0, 255),
        hsv,
      )
      hsv[1] = (hsv[1] * 0.45f).coerceIn(0f, 0.55f)
      hsv[2] = if (hsv[2] > 0.72f) 0.24f else 0.90f
      val adjusted = AndroidColor.HSVToColor(hsv)
      return isLegacy to (0xFF000000L or (adjusted.toLong() and 0x00FFFFFFL))
    } else {
      return isLegacy to 0xFF1F2A3AL
    }

    // If the edge is pure near-white, add a subtle cool-slate softening so it isn't stark
    val luminance = (0.299f * finalR + 0.587f * finalG + 0.114f * finalB) / 255f
    val outColor =
      if (isLegacy && luminance > 0.94f) {
        0xFFE8EEF5L
      } else {
        0xFF000000L or ((finalR.toLong() shl 16) or (finalG.toLong() shl 8) or finalB.toLong())
      }
    return isLegacy to outColor
  }
}
