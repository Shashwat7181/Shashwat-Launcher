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

data class WallpaperCropSpec(
  val leftNorm: Float = 0f,
  val topNorm: Float = 0f,
  val rightNorm: Float = 1f,
  val bottomNorm: Float = 1f,
  val rotationDegrees: Int = 0,
  val flipHorizontal: Boolean = false,
)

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
  private val sourceMasterFile = File(appContext.filesDir, WALLPAPER_SOURCE_FILENAME)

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
    saveWallpaperWithCrop(uri = uri, existingFile = null, cropSpec = WallpaperCropSpec())

  /**
   * Processes a photo URI or existing wallpaper file with user crop bounds, rotation,
   * and horizontal flip. Decodes bounded memory on Dispatchers.IO, crops to the exact
   * visible rectangle, and saves a crisp 720p RGB_565 JPEG to internal storage.
   */
  suspend fun saveWallpaperWithCrop(
    uri: Uri?,
    existingFile: File?,
    cropSpec: WallpaperCropSpec,
    attributionOverride: String? = null,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      _wallpaperState.update { it.copy(isLoading = true, errorMessage = null) }
      runCatching {
        val rawBytes =
          when {
            uri != null -> {
              val bytes = readUriBytesBounded(uri)
              saveMasterSourceBestEffort(bytes)
              bytes
            }
            existingFile != null && existingFile == wallpaperFile &&
              sourceMasterFile.exists() && sourceMasterFile.length() > 0L ->
              sourceMasterFile.readBytes()
            existingFile != null && existingFile.exists() -> existingFile.readBytes()
            else -> throw IllegalStateException("No wallpaper source selected.")
          }
        saveDownsampledJpeg(rawBytes, cropSpec)
        val dominantColor = WallpaperColorExtractor.extractDominantColor(wallpaperFile)
        val finalAttribution = if (uri != null) null else attributionOverride
        preferencesRepository.setWallpaperAttribution(finalAttribution)
        preferencesRepository.setWallpaperDominantColorArgb(dominantColor)
        val timestamp = System.currentTimeMillis()
        _wallpaperState.update {
          it.copy(
            filePath = wallpaperFile.absolutePath,
            versionTimestamp = timestamp,
            isLoading = false,
            attribution = finalAttribution,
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
        saveMasterSourceBestEffort(imageBytes)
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
      if (sourceMasterFile.exists()) {
        sourceMasterFile.delete()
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

  private fun saveDownsampledJpeg(
    sourceBytes: ByteArray,
    cropSpec: WallpaperCropSpec = WallpaperCropSpec(),
  ) {
    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, boundsOptions)

    require(boundsOptions.outWidth > 0 && boundsOptions.outHeight > 0) {
      "Selected file is not a valid image."
    }

    val cropSpanW = (cropSpec.rightNorm - cropSpec.leftNorm).coerceIn(0.15f, 1f)
    val cropSpanH = (cropSpec.bottomNorm - cropSpec.topNorm).coerceIn(0.15f, 1f)
    val zoomBoost = (1f / minOf(cropSpanW, cropSpanH)).coerceIn(1f, 3.0f)

    val dm = appContext.resources.displayMetrics
    val screenShortSide = minOf(dm.widthPixels, dm.heightPixels).coerceIn(1080, 1440)
    val screenLongSide = maxOf(dm.widthPixels, dm.heightPixels).coerceIn(2200, MAX_WALLPAPER_DIMENSION)
    val isLandscape = boundsOptions.outWidth > boundsOptions.outHeight
    val decodeTargetWidth =
      ((if (isLandscape) screenLongSide else screenShortSide) * zoomBoost).toInt()
    val decodeTargetHeight =
      ((if (isLandscape) screenShortSide else screenLongSide) * zoomBoost).toInt()

    val decodeOptions =
      BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(boundsOptions, decodeTargetWidth, decodeTargetHeight)
        inPreferredConfig = Bitmap.Config.ARGB_8888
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

      val normalizedRot = ((cropSpec.rotationDegrees % 360) + 360) % 360
      if (normalizedRot != 0 || cropSpec.flipHorizontal) {
        val userMatrix = Matrix()
        if (cropSpec.flipHorizontal) {
          userMatrix.postScale(-1f, 1f)
        }
        if (normalizedRot != 0) {
          userMatrix.postRotate(normalizedRot.toFloat())
        }
        val transformed =
          Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, userMatrix, true)
        if (transformed !== bitmap) {
          bitmap.recycle()
          bitmap = transformed
        }
      }

      val leftNorm = cropSpec.leftNorm.coerceIn(0f, 0.95f)
      val topNorm = cropSpec.topNorm.coerceIn(0f, 0.95f)
      val rightNorm = cropSpec.rightNorm.coerceIn(leftNorm + 0.05f, 1f)
      val bottomNorm = cropSpec.bottomNorm.coerceIn(topNorm + 0.05f, 1f)
      val hasCrop = leftNorm > 0.002f || topNorm > 0.002f || rightNorm < 0.998f || bottomNorm < 0.998f
      if (hasCrop) {
        val cropX = (leftNorm * bitmap.width).toInt().coerceIn(0, (bitmap.width - 2).coerceAtLeast(0))
        val cropY = (topNorm * bitmap.height).toInt().coerceIn(0, (bitmap.height - 2).coerceAtLeast(0))
        val cropW = ((rightNorm - leftNorm) * bitmap.width).toInt().coerceIn(1, bitmap.width - cropX)
        val cropH = ((bottomNorm - topNorm) * bitmap.height).toInt().coerceIn(1, bitmap.height - cropY)
        val cropped = Bitmap.createBitmap(bitmap, cropX, cropY, cropW, cropH)
        if (cropped !== bitmap) {
          bitmap.recycle()
          bitmap = cropped
        }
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

  private fun saveMasterSourceBestEffort(sourceBytes: ByteArray) {
    try {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return

      val decodeOpts =
        BitmapFactory.Options().apply {
          inSampleSize =
            calculateInSampleSize(bounds, MAX_WALLPAPER_DIMENSION, MAX_WALLPAPER_DIMENSION)
          inPreferredConfig = Bitmap.Config.ARGB_8888
        }
      val bmp = BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, decodeOpts) ?: return
      try {
        val tempFile = File(appContext.filesDir, "$WALLPAPER_SOURCE_FILENAME.tmp")
        FileOutputStream(tempFile).use { out ->
          bmp.compress(Bitmap.CompressFormat.JPEG, 96, out)
          out.flush()
        }
        if (!tempFile.renameTo(sourceMasterFile)) {
          tempFile.copyTo(sourceMasterFile, overwrite = true)
          tempFile.delete()
        }
      } finally {
        if (!bmp.isRecycled) bmp.recycle()
      }
    } catch (_: Exception) {
      // Optional master cache; crop fallback remains available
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
    const val WALLPAPER_SOURCE_FILENAME = "shashwat_wallpaper_source.jpg"
    private const val MAX_WALLPAPER_DIMENSION = 2880
    private const val BING_BASE_URL = "https://www.bing.com"
    private const val BING_ARCHIVE_URL =
      "https://www.bing.com/HPImageArchive.aspx?format=js&idx=0&n=1&mkt=en-US"
    private const val JPEG_QUALITY = 95
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val MAX_JSON_BYTES = 128 * 1024
    private const val MAX_IMAGE_BYTES = 20 * 1024 * 1024
  }
}
