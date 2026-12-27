package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.unit.dp
import com.example.data.model.WallpaperState
import com.example.util.WallpaperColorExtractor
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Zero-permission custom wallpaper engine for Shashwat Launcher.
 *
 * Strictly avoids Android's WallpaperManager (often blocked by enterprise Knox/MDM policies)
 * by downsampling selected gallery photos or Bing daily wallpapers directly into private
 * app storage (`filesDir/shashwat_wallpaper.jpg`) for rendering on a root Compose layer.
 */
class WallpaperRepository(
  private val context: Context,
  private val preferencesRepository: LauncherPreferencesRepository,
) {
  private val appContext = context.applicationContext
  private val wallpaperFile = File(appContext.filesDir, WALLPAPER_FILENAME)

  private val _wallpaperState =
    MutableStateFlow(
      WallpaperState(
        filePath = if (wallpaperFile.exists() && wallpaperFile.length() > 0L) {
          wallpaperFile.absolutePath
        } else {
          null
        },
        versionTimestamp = if (wallpaperFile.exists()) wallpaperFile.lastModified() else 0L,
      )
    )
  val wallpaperState: StateFlow<WallpaperState> = _wallpaperState.asStateFlow()

  fun syncAppearance(
    dimOpacity: Float,
    blurRadiusDp: Float,
    attribution: String?,
    dominantColorArgb: Long? = null,
  ) {
    _wallpaperState.update { current ->
      current.copy(
        dimOpacity = dimOpacity.coerceIn(0.0f, 0.80f),
        blurRadius = blurRadiusDp.coerceIn(0f, 20f).dp,
        attribution = attribution,
        dominantColorArgb = dominantColorArgb ?: current.dominantColorArgb,
      )
    }
  }

  /** Extracts the dominant color for an existing custom wallpaper if not cached yet. */
  suspend fun ensureDominantColorExtracted() =
    withContext(Dispatchers.IO) {
      if (_wallpaperState.value.dominantColorArgb != null) return@withContext
      if (!wallpaperFile.exists() || wallpaperFile.length() <= 0L) return@withContext
      val extracted = WallpaperColorExtractor.extractDominantColor(wallpaperFile)
      if (extracted != null) {
        preferencesRepository.setWallpaperDominantColorArgb(extracted)
        _wallpaperState.update { it.copy(dominantColorArgb = extracted) }
      }
    }

  /**
   * Processes a photo URI returned by ActivityResultContracts.PickVisualMedia(ImageOnly).
   * Decodes image bounds first on Dispatchers.IO and applies inSampleSize matching device
   * screen dimensions to avoid OutOfMemoryError on low-RAM devices.
   */
  suspend fun saveWallpaperFromUri(uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
      _wallpaperState.update { it.copy(isLoading = true, errorMessage = null) }
      runCatching {
        val rawBytes = readUriBytesBounded(uri)
        saveDownsampledJpeg(rawBytes)
        val dominantColor = WallpaperColorExtractor.extractDominantColor(wallpaperFile)
        preferencesRepository.setWallpaperAttribution(null)
        preferencesRepository.setWallpaperDominantColorArgb(dominantColor)
        val timestamp = System.currentTimeMillis()
        _wallpaperState.update {
          it.copy(
            filePath = wallpaperFile.absolutePath,
            versionTimestamp = timestamp,
            isLoading = false,
            attribution = null,
            errorMessage = null,
            dominantColorArgb = dominantColor,
          )
        }
        wallpaperFile.absolutePath
      }.onFailure { error ->
        _wallpaperState.update {
          it.copy(
            isLoading = false,
            errorMessage = error.message ?: "Unable to load selected wallpaper.",
          )
        }
      }
    }

  /**
   * Fetches today's HD wallpaper from Bing's public JSON endpoint, downloads it over HTTPS,
   * downsamples it to the device's screen bounds, and saves it to internal storage.
   */
  suspend fun fetchDailyBingWallpaper(): Result<String> =
    withContext(Dispatchers.IO) {
      _wallpaperState.update { it.copy(isLoading = true, errorMessage = null) }
      runCatching {
        val metadataJson = downloadBytes(BING_ARCHIVE_URL, MAX_JSON_BYTES).toString(Charsets.UTF_8)
        val root = JSONObject(metadataJson)
        val images = root.getJSONArray("images")
        require(images.length() > 0) { "No Bing daily image returned." }

        val firstImage = images.getJSONObject(0)
        val relativePath = firstImage.getString("url")
        val title =
          firstImage.optString("title")
            .ifBlank { firstImage.optString("copyright") }
            .ifBlank { "Bing Daily Wallpaper" }

        val imageUrl =
          if (relativePath.startsWith("https://")) {
            relativePath
          } else {
            val normalizedPath =
              if (relativePath.startsWith("/")) relativePath else "/$relativePath"
            "$BING_BASE_URL$normalizedPath"
          }

        val parsedUrl = URL(imageUrl)
        require(
          parsedUrl.protocol.equals("https", ignoreCase = true) &&
            (parsedUrl.host.equals("www.bing.com", ignoreCase = true) ||
              parsedUrl.host.equals("bing.com", ignoreCase = true))
        ) { "Unexpected wallpaper host." }

        val imageBytes = downloadBytes(imageUrl, MAX_IMAGE_BYTES)
        saveDownsampledJpeg(imageBytes)
        val dominantColor = WallpaperColorExtractor.extractDominantColor(wallpaperFile)
        preferencesRepository.setWallpaperAttribution(title)
        preferencesRepository.setWallpaperDominantColorArgb(dominantColor)
        val timestamp = System.currentTimeMillis()
        _wallpaperState.update {
          it.copy(
            filePath = wallpaperFile.absolutePath,
            versionTimestamp = timestamp,
            isLoading = false,
            attribution = title,
            errorMessage = null,
            dominantColorArgb = dominantColor,
          )
        }
        title
      }.onFailure { error ->
        _wallpaperState.update {
          it.copy(
            isLoading = false,
            errorMessage = error.message ?: "Could not fetch Bing Daily Wallpaper.",
          )
        }
      }
    }

  suspend fun clearWallpaper() =
    withContext(Dispatchers.IO) {
      if (wallpaperFile.exists()) {
        wallpaperFile.delete()
      }
      preferencesRepository.setWallpaperAttribution(null)
      preferencesRepository.setWallpaperDominantColorArgb(null)
      _wallpaperState.update {
        it.copy(
          filePath = null,
          versionTimestamp = System.currentTimeMillis(),
          attribution = null,
          errorMessage = null,
          dominantColorArgb = null,
        )
      }
    }

  suspend fun setDimOpacity(dimOpacity: Float) {
    val clamped = dimOpacity.coerceIn(0.0f, 0.80f)
    _wallpaperState.update { it.copy(dimOpacity = clamped) }
    preferencesRepository.setWallpaperDimOpacity(clamped)
  }

  suspend fun setBlurRadiusDp(blurDp: Float) {
    val clamped = blurDp.coerceIn(0f, 20f)
    _wallpaperState.update { it.copy(blurRadius = clamped.dp) }
    preferencesRepository.setWallpaperBlurRadiusDp(clamped)
  }

  fun clearError() {
    _wallpaperState.update { it.copy(errorMessage = null) }
  }

  private fun readUriBytesBounded(uri: Uri): ByteArray {
    val input =
      appContext.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException("Cannot open selected image stream.")
    return input.use { stream -> readStreamBounded(stream, MAX_IMAGE_BYTES) }
  }

  private fun downloadBytes(urlString: String, maxBytes: Int): ByteArray {
    val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
      connectTimeout = CONNECT_TIMEOUT_MS
      readTimeout = READ_TIMEOUT_MS
      requestMethod = "GET"
      instanceFollowRedirects = true
      setRequestProperty("Accept", "application/json, image/*")
    }
    try {
      val code = connection.responseCode
      if (code !in 200..299) {
        throw IllegalStateException("Server returned HTTP $code.")
      }
      return connection.inputStream.use { stream -> readStreamBounded(stream, maxBytes) }
    } finally {
      connection.disconnect()
    }
  }

  private fun readStreamBounded(stream: java.io.InputStream, maxBytes: Int): ByteArray {
    val buffer = ByteArray(8 * 1024)
    val output = ByteArrayOutputStream()
    var total = 0
    while (true) {
      val read = stream.read(buffer)
      if (read == -1) break
      total += read
      if (total > maxBytes) {
        throw IllegalStateException("Image exceeds maximum allowed size.")
      }
      output.write(buffer, 0, read)
    }
    return output.toByteArray()
  }

  private fun saveDownsampledJpeg(sourceBytes: ByteArray) {
    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, boundsOptions)

    require(boundsOptions.outWidth > 0 && boundsOptions.outHeight > 0) {
      "Selected file is not a valid image."
    }

    val isLandscape = boundsOptions.outWidth > boundsOptions.outHeight
    val targetWidth = if (isLandscape) MAX_WALLPAPER_DIMENSION else TARGET_WALLPAPER_SHORT_SIDE
    val targetHeight = if (isLandscape) TARGET_WALLPAPER_SHORT_SIDE else MAX_WALLPAPER_DIMENSION

    val decodeOptions =
      BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(boundsOptions, targetWidth, targetHeight)
        inPreferredConfig = Bitmap.Config.RGB_565
      }

    var bitmap =
      BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, decodeOptions)
        ?: throw IllegalStateException("Failed to decode image bitmap.")

    try {
      val rotated = applyExifOrientation(sourceBytes, bitmap)
      if (rotated !== bitmap) {
        bitmap.recycle()
        bitmap = rotated
      }

      val currentMax = maxOf(bitmap.width, bitmap.height)
      if (currentMax > MAX_WALLPAPER_DIMENSION) {
        val ratio = MAX_WALLPAPER_DIMENSION.toFloat() / currentMax.toFloat()
        val scaledWidth = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val scaledHeight = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, scaledWidth, scaledHeight, true)
        if (scaled !== bitmap) {
          bitmap.recycle()
          bitmap = scaled
        }
      }

      if (bitmap.config != Bitmap.Config.RGB_565) {
        val rgb565 = bitmap.copy(Bitmap.Config.RGB_565, false)
        if (rgb565 != null) {
          bitmap.recycle()
          bitmap = rgb565
        }
      }

      val tempFile = File(appContext.filesDir, "$WALLPAPER_FILENAME.tmp")
      FileOutputStream(tempFile).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        out.flush()
      }
      if (!tempFile.renameTo(wallpaperFile)) {
        tempFile.copyTo(wallpaperFile, overwrite = true)
        tempFile.delete()
      }
    } finally {
      if (!bitmap.isRecycled) {
        bitmap.recycle()
      }
    }
  }

  private fun calculateInSampleSize(
    options: BitmapFactory.Options,
    reqWidth: Int,
    reqHeight: Int,
  ): Int {
    val height = options.outHeight
    val width = options.outWidth
    var inSampleSize = 1

    if (height > reqHeight || width > reqWidth) {
      val halfHeight = height / 2
      val halfWidth = width / 2
      while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
        inSampleSize *= 2
      }
    }
    return inSampleSize.coerceAtLeast(1)
  }

  private fun applyExifOrientation(sourceBytes: ByteArray, bitmap: Bitmap): Bitmap {
    val orientation =
      try {
        ByteArrayInputStream(sourceBytes).use { input ->
          ExifInterface(input).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
          )
        }
      } catch (_: Exception) {
        ExifInterface.ORIENTATION_NORMAL
      }

    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      else -> return bitmap
    }

    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  companion object {
    const val WALLPAPER_FILENAME = "shashwat_wallpaper.jpg"
    private const val MAX_WALLPAPER_DIMENSION = 1280
    private const val TARGET_WALLPAPER_SHORT_SIDE = 720
    private const val BING_BASE_URL = "https://www.bing.com"
    private const val BING_ARCHIVE_URL =
      "https://www.bing.com/HPImageArchive.aspx?format=js&idx=0&n=1&mkt=en-US"
    private const val JPEG_QUALITY = 88
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val MAX_JSON_BYTES = 128 * 1024
    private const val MAX_IMAGE_BYTES = 20 * 1024 * 1024
  }
}
