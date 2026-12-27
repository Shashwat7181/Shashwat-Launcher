package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropRotate
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.repository.WallpaperCropSpec
import com.example.ui.theme.FluentTheme
import java.io.ByteArrayInputStream
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class WallpaperCropAspect(val label: String) {
  SCREEN("Screen"),
  WIDE("Parallax"),
  SQUARE("Square"),
}

/**
 * Interactive full-screen Wallpaper Crop & Customize editor with pinch-to-zoom, pan,
 * 90-degree rotation, horizontal flip, Home Screen preview overlay, dimness slider,
 * and auto wallpaper accent tinting.
 */
@Composable
fun WallpaperCropEditorDialog(
  sourceUri: Uri?,
  existingFilePath: String?,
  initialDimOpacity: Float,
  initialAutoTint: Boolean,
  onApply: (WallpaperCropSpec, Float, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val acrylic = FluentTheme.acrylic
  val displayMetrics = context.resources.displayMetrics
  val screenAspect =
    (displayMetrics.widthPixels.toFloat() / displayMetrics.heightPixels.coerceAtLeast(1).toFloat())
      .coerceIn(0.42f, 0.72f)

  var baseBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var orientedBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var isLoadingPreview by remember { mutableStateOf(true) }
  var loadFailed by remember { mutableStateOf(false) }

  var rotationDegrees by remember { mutableIntStateOf(0) }
  var flipHorizontal by remember { mutableStateOf(false) }
  var aspectMode by remember { mutableStateOf(WallpaperCropAspect.SCREEN) }
  var zoom by remember { mutableFloatStateOf(1f) }
  var panOffset by remember { mutableStateOf(Offset.Zero) }
  var cropBoxSize by remember { mutableStateOf(IntSize.Zero) }

  var dimOpacity by remember { mutableFloatStateOf(initialDimOpacity.coerceIn(0f, 0.80f)) }
  var autoTint by remember { mutableStateOf(initialAutoTint) }
  var showHomePreviewOverlay by remember { mutableStateOf(true) }

  LaunchedEffect(sourceUri, existingFilePath) {
    isLoadingPreview = true
    loadFailed = false
    val prevBase = baseBitmap
    val prevOriented = orientedBitmap
    orientedBitmap = null
    baseBitmap = null
    if (prevOriented != null && prevOriented !== prevBase && !prevOriented.isRecycled) {
      prevOriented.recycle()
    }
    if (prevBase != null && !prevBase.isRecycled) {
      prevBase.recycle()
    }
    val decoded =
      withContext(Dispatchers.IO) {
        loadBoundedPreviewBitmap(context, sourceUri, existingFilePath)
      }
    if (decoded != null) {
      baseBitmap = decoded
      isLoadingPreview = false
    } else {
      isLoadingPreview = false
      loadFailed = true
    }
  }

  LaunchedEffect(baseBitmap, rotationDegrees, flipHorizontal) {
    val src = baseBitmap
    if (src == null || src.isRecycled) {
      orientedBitmap = null
      return@LaunchedEffect
    }
    val normRot = ((rotationDegrees % 360) + 360) % 360
    val nextOriented =
      if (normRot == 0 && !flipHorizontal) {
        src
      } else {
        withContext(Dispatchers.Default) {
          val m = Matrix()
          if (flipHorizontal) m.postScale(-1f, 1f)
          if (normRot != 0) m.postRotate(normRot.toFloat())
          Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        }
      }
    val prev = orientedBitmap
    orientedBitmap = nextOriented
    if (prev != null && prev !== src && prev !== nextOriented && !prev.isRecycled) {
      prev.recycle()
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      val currentOriented = orientedBitmap
      val currentBase = baseBitmap
      if (currentOriented != null && currentOriented !== currentBase && !currentOriented.isRecycled) {
        currentOriented.recycle()
      }
      if (currentBase != null && !currentBase.isRecycled) {
        currentBase.recycle()
      }
    }
  }

  val previewImageBitmap =
    remember(orientedBitmap) { orientedBitmap?.takeIf { !it.isRecycled }?.asImageBitmap() }

  val targetAspectRatio =
    when (aspectMode) {
      WallpaperCropAspect.SCREEN -> screenAspect
      WallpaperCropAspect.WIDE -> 0.75f
      WallpaperCropAspect.SQUARE -> 1.0f
    }

  fun clampTransform(
    nextZoom: Float,
    nextPan: Offset,
    boxSize: IntSize,
    bmp: Bitmap?,
  ): Pair<Float, Offset> {
    val clampedZoom = nextZoom.coerceIn(1f, 4f)
    if (bmp == null || boxSize.width <= 0 || boxSize.height <= 0) {
      return clampedZoom to Offset.Zero
    }
    val cw = boxSize.width.toFloat()
    val ch = boxSize.height.toFloat()
    val baseScale = maxOf(cw / bmp.width.toFloat(), ch / bmp.height.toFloat())
    val totalScale = baseScale * clampedZoom
    val drawnW = bmp.width * totalScale
    val drawnH = bmp.height * totalScale
    val maxPanX = ((drawnW - cw) / 2f).coerceAtLeast(0f)
    val maxPanY = ((drawnH - ch) / 2f).coerceAtLeast(0f)
    return clampedZoom to
      Offset(
        x = nextPan.x.coerceIn(-maxPanX, maxPanX),
        y = nextPan.y.coerceIn(-maxPanY, maxPanY),
      )
  }

  fun buildCurrentCropSpec(): WallpaperCropSpec {
    val bmp = orientedBitmap ?: return WallpaperCropSpec(rotationDegrees = rotationDegrees, flipHorizontal = flipHorizontal)
    if (cropBoxSize.width <= 0 || cropBoxSize.height <= 0) {
      return WallpaperCropSpec(rotationDegrees = rotationDegrees, flipHorizontal = flipHorizontal)
    }
    val cw = cropBoxSize.width.toFloat()
    val ch = cropBoxSize.height.toFloat()
    val baseScale = maxOf(cw / bmp.width.toFloat(), ch / bmp.height.toFloat())
    val totalScale = baseScale * zoom
    val drawnW = bmp.width * totalScale
    val drawnH = bmp.height * totalScale
    val normW = (cw / drawnW).coerceIn(0.05f, 1f)
    val normH = (ch / drawnH).coerceIn(0.05f, 1f)
    val centerNormX = 0.5f - (panOffset.x / drawnW)
    val centerNormY = 0.5f - (panOffset.y / drawnH)
    val left = (centerNormX - normW / 2f).coerceIn(0f, 1f - normW)
    val top = (centerNormY - normH / 2f).coerceIn(0f, 1f - normH)
    return WallpaperCropSpec(
      leftNorm = left,
      topNorm = top,
      rightNorm = (left + normW).coerceIn(left + 0.05f, 1f),
      bottomNorm = (top + normH).coerceIn(top + 0.05f, 1f),
      rotationDegrees = rotationDegrees,
      flipHorizontal = flipHorizontal,
    )
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .zIndex(25f)
        .background(Color(0xFF0C0E13))
        .statusBarsPadding()
        .navigationBarsPadding()
        .testTag("wallpaper_crop_editor"),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Top Action Bar
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("wallpaper_crop_cancel"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Cancel wallpaper crop",
            tint = Color.White,
          )
        }
        Text(
          text = "Crop & Customize",
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
          fontWeight = FontWeight.SemiBold,
        )
        Button(
          onClick = { onApply(buildCurrentCropSpec(), dimOpacity, autoTint) },
          enabled = previewImageBitmap != null,
          colors = ButtonDefaults.buttonColors(containerColor = acrylic.accentColor),
          shape = FluentPillShape,
          modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("wallpaper_crop_apply"),
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Apply", fontWeight = FontWeight.SemiBold)
        }
      }

      // Interactive Pinch & Drag Crop Viewport
      BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 24.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
      ) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val boxModifier =
          if (maxW / maxH.coerceAtLeast(1f) > targetAspectRatio) {
            Modifier.aspectRatio(targetAspectRatio, matchHeightConstraintsFirst = true)
          } else {
            Modifier.aspectRatio(targetAspectRatio, matchHeightConstraintsFirst = false)
          }

        when {
          isLoadingPreview -> {
            CircularProgressIndicator(color = acrylic.accentColor)
          }
          loadFailed || previewImageBitmap == null -> {
            Text(
              text = "Could not load selected image.",
              color = Color.White.copy(alpha = 0.78f),
              style = MaterialTheme.typography.bodyMedium,
            )
          }
          else -> {
            Box(
              modifier =
                boxModifier
                  .clip(RoundedCornerShape(26.dp))
                  .background(Color.Black)
                  .onSizeChanged { newSize ->
                    cropBoxSize = newSize
                    val (_, clamped) = clampTransform(zoom, panOffset, newSize, orientedBitmap)
                    panOffset = clamped
                  }
                  .pointerInput(orientedBitmap, aspectMode) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                      val (nz, np) =
                        clampTransform(
                          zoom * gestureZoom,
                          panOffset + pan,
                          cropBoxSize,
                          orientedBitmap,
                        )
                      zoom = nz
                      panOffset = np
                    }
                  }
                  .border(1.5.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(26.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Image(
                bitmap = previewImageBitmap,
                contentDescription = "Wallpaper crop preview",
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier.fillMaxSize().graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panOffset.x
                    translationY = panOffset.y
                  },
              )

              // Live dimness preview scrim
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = dimOpacity)),
              )

              // Subtle rule-of-thirds crop grid
              Canvas(modifier = Modifier.fillMaxSize()) {
                val lineColor = Color.White.copy(alpha = 0.22f)
                val strokePx = 1.dp.toPx()
                drawLine(lineColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), strokePx)
                drawLine(lineColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), strokePx)
                drawLine(lineColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), strokePx)
                drawLine(lineColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), strokePx)
              }

              // Optional Home Clock & Dock Preview Silhouette
              if (showHomePreviewOverlay) {
                Column(
                  modifier = Modifier.fillMaxSize().padding(16.dp),
                  verticalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column {
                    Text(
                      text = "10:48",
                      color = Color.White.copy(alpha = 0.90f),
                      fontSize = 30.sp,
                      fontWeight = FontWeight.Light,
                    )
                    Text(
                      text = "Sun, Dec 27",
                      color = Color.White.copy(alpha = 0.72f),
                      fontSize = 11.sp,
                    )
                  }
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.fillMaxWidth()
                          .height(22.dp)
                          .clip(FluentPillShape)
                          .background(Color.White.copy(alpha = 0.20f)),
                    )
                    Row(
                      modifier =
                        Modifier.fillMaxWidth()
                          .clip(RoundedCornerShape(16.dp))
                          .background(Color.Black.copy(alpha = 0.28f))
                          .padding(horizontal = 10.dp, vertical = 8.dp),
                      horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                      repeat(5) {
                        Box(
                          modifier =
                            Modifier.size(22.dp)
                              .clip(RoundedCornerShape(percent = 36))
                              .background(Color.White.copy(alpha = 0.28f)),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Bottom Customization Sheet
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(Color(0xFF171A21))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Aspect Ratio Pills + Transform Buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WallpaperCropAspect.entries.forEach { option ->
              val selected = aspectMode == option
              Box(
                modifier =
                  Modifier.sizeIn(minHeight = 40.dp)
                    .clip(FluentPillShape)
                    .background(
                      if (selected) acrylic.accentColor else Color.White.copy(alpha = 0.10f)
                    )
                    .clickable {
                      aspectMode = option
                      zoom = 1f
                      panOffset = Offset.Zero
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = option.label,
                  color = Color.White,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                )
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            IconButton(
              onClick = {
                rotationDegrees = (rotationDegrees + 90) % 360
                zoom = 1f
                panOffset = Offset.Zero
              },
              modifier = Modifier.testTag("wallpaper_crop_rotate"),
            ) {
              Icon(Icons.Rounded.CropRotate, contentDescription = "Rotate 90 degrees", tint = Color.White)
            }
            IconButton(
              onClick = {
                flipHorizontal = !flipHorizontal
                panOffset = Offset(-panOffset.x, panOffset.y)
              },
              modifier = Modifier.testTag("wallpaper_crop_flip"),
            ) {
              Icon(
                Icons.Rounded.Flip,
                contentDescription = "Flip horizontally",
                tint = if (flipHorizontal) acrylic.accentColor else Color.White,
              )
            }
            IconButton(
              onClick = { showHomePreviewOverlay = !showHomePreviewOverlay },
              modifier = Modifier.testTag("wallpaper_crop_preview_toggle"),
            ) {
              Icon(
                Icons.Rounded.Visibility,
                contentDescription = "Toggle Home screen preview",
                tint = if (showHomePreviewOverlay) acrylic.accentColor else Color.White.copy(alpha = 0.65f),
              )
            }
            IconButton(
              onClick = {
                rotationDegrees = 0
                flipHorizontal = false
                zoom = 1f
                panOffset = Offset.Zero
                aspectMode = WallpaperCropAspect.SCREEN
              },
              modifier = Modifier.testTag("wallpaper_crop_reset"),
            ) {
              Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset crop", tint = Color.White)
            }
          }
        }

        // Dimness Customization Slider
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Dimness Scrim",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "${(dimOpacity * 100).roundToInt()}%",
              style = MaterialTheme.typography.labelMedium,
              color = acrylic.accentColor,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Slider(
            value = dimOpacity,
            onValueChange = { dimOpacity = it },
            valueRange = 0f..0.80f,
            colors =
              SliderDefaults.colors(
                thumbColor = acrylic.accentColor,
                activeTrackColor = acrylic.accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
              ),
          )
        }

        // Auto Wallpaper Accent Switch
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { autoTint = !autoTint }
              .padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Rounded.AspectRatio,
              contentDescription = null,
              tint = acrylic.accentColor,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Match theme accent color from wallpaper",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White,
            )
          }
          Switch(
            checked = autoTint,
            onCheckedChange = { autoTint = it },
            colors = SwitchDefaults.colors(checkedTrackColor = acrylic.accentColor),
          )
        }
      }
    }
  }
}

private fun loadBoundedPreviewBitmap(
  context: Context,
  uri: Uri?,
  existingFilePath: String?,
): Bitmap? {
  return try {
    val bytes =
      when {
        uri != null ->
          context.contentResolver.openInputStream(uri)?.use { stream ->
            val buf = ByteArray(8 * 1024)
            val out = java.io.ByteArrayOutputStream()
            var total = 0
            while (true) {
              val read = stream.read(buf)
              if (read == -1) break
              total += read
              if (total > 20 * 1024 * 1024) return null
              out.write(buf, 0, read)
            }
            out.toByteArray()
          }
        existingFilePath != null -> {
          val baseFile = File(existingFilePath)
          val masterSibling =
            baseFile.parentFile?.let {
              File(it, com.example.data.repository.WallpaperRepository.WALLPAPER_SOURCE_FILENAME)
            }
          val resolvedFile =
            if (masterSibling != null && masterSibling.exists() && masterSibling.length() in 1L..(20L * 1024L * 1024L)) {
              masterSibling
            } else {
              baseFile
            }
          if (resolvedFile.exists() && resolvedFile.length() in 1L..(20L * 1024L * 1024L)) {
            resolvedFile.readBytes()
          } else {
            null
          }
        }
        else -> null
      } ?: return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sample = 1
    while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) {
      sample *= 2
    }

    val decodeOpts =
      BitmapFactory.Options().apply {
        inSampleSize = sample.coerceAtLeast(1)
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null

    val orientation =
      try {
        ByteArrayInputStream(bytes).use {
          ExifInterface(it).getAttributeInt(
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
      else -> return bmp
    }
    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
    if (rotated !== bmp) bmp.recycle()
    rotated
  } catch (_: Exception) {
    null
  }
}
