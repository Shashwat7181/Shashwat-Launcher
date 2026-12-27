package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.example.ui.theme.FluentTheme
import com.example.ui.theme.MidnightCanvasAzure
import com.example.ui.theme.MidnightCanvasDeep
import com.example.ui.theme.MidnightCanvasMid
import com.example.ui.theme.MidnightCanvasScrim
import com.example.ui.theme.MidnightCanvasTop

/**
 * Zero-bitmap midnight-to-azure Fluent gradient Canvas fallback used when no
 * custom gallery wallpaper is configured. Keeps memory usage near zero on low-RAM devices.
 */
@Composable
fun DefaultWallpaperCanvas(
  modifier: Modifier = Modifier,
  scrimAlpha: Float = 0.22f,
) {
  val accentGlow = FluentTheme.acrylic.accentColor

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height

    // Base rich midnight-to-azure vertical gradient
    drawRect(
      brush =
        Brush.verticalGradient(
          colors =
            listOf(
              MidnightCanvasTop,
              MidnightCanvasMid,
              MidnightCanvasDeep,
              MidnightCanvasAzure,
            ),
          startY = 0f,
          endY = h,
        )
    )

    // Upper-left ambient azure bloom
    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              accentGlow.copy(alpha = 0.30f),
              MidnightCanvasAzure.copy(alpha = 0.14f),
              Color.Transparent,
            ),
          center = Offset(w * 0.18f, h * 0.22f),
          radius = maxOf(w, h) * 0.58f,
        ),
      center = Offset(w * 0.18f, h * 0.22f),
      radius = maxOf(w, h) * 0.58f,
    )

    // Sweeping Fluent translucent silk wave ribbon (upper mid)
    val upperWave =
      Path().apply {
        moveTo(0f, h * 0.52f)
        cubicTo(
          w * 0.28f,
          h * 0.38f,
          w * 0.65f,
          h * 0.60f,
          w,
          h * 0.44f,
        )
        lineTo(w, h * 0.85f)
        cubicTo(
          w * 0.62f,
          h * 0.72f,
          w * 0.25f,
          h * 0.88f,
          0f,
          h * 0.76f,
        )
        close()
      }
    drawPath(
      path = upperWave,
      brush =
        Brush.linearGradient(
          colors =
            listOf(
              accentGlow.copy(alpha = 0.24f),
              Color.White.copy(alpha = 0.08f),
              Color.Transparent,
            ),
          start = Offset(0f, h * 0.40f),
          end = Offset(w, h * 0.85f),
        ),
    )

    // Lower-right luminous cyan/azure horizon glow
    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              Color(0xFF4CC2FF).copy(alpha = 0.26f),
              accentGlow.copy(alpha = 0.12f),
              Color.Transparent,
            ),
          center = Offset(w * 0.86f, h * 0.74f),
          radius = maxOf(w, h) * 0.52f,
        ),
      center = Offset(w * 0.86f, h * 0.74f),
      radius = maxOf(w, h) * 0.52f,
    )

    // Soft bottom docking legibility scrim
    val clampedScrim = scrimAlpha.coerceIn(0f, 0.85f)
    drawRect(
      brush =
        Brush.verticalGradient(
          colors =
            listOf(
              MidnightCanvasScrim.copy(alpha = clampedScrim * 0.45f),
              Color.Transparent,
              Color.Black.copy(alpha = clampedScrim),
            ),
          startY = 0f,
          endY = h,
        )
    )
  }
}
