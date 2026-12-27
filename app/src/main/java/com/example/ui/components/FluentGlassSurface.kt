package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FluentTheme
import kotlin.random.Random

/** Standard Fluent rounded sheet/card shape. */
val FluentCardShape: Shape = RoundedCornerShape(24.dp)

/** Standard Fluent pill shape for search bars and quick chips. */
val FluentPillShape: Shape = RoundedCornerShape(percent = 50)

/**
 * Cached 64x64 procedural Acrylic frosted grain tile (~16 KB total in memory)
 * eliminating color banding and recreating Windows 11's sandblasted glass texture
 * at near-zero GPU cost.
 */
private val CachedMicaNoiseBrush: ShaderBrush by lazy {
  val size = 64
  val pixels = IntArray(size * size)
  val rng = Random(2026)
  for (i in pixels.indices) {
    val shade = if (rng.nextBoolean()) 255 else 0
    val alpha = rng.nextInt(4, 14) // subtle 1.5%..5.5% grain
    pixels[i] = (alpha shl 24) or (shade shl 16) or (shade shl 8) or shade
  }
  val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
  val shader = BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
  ShaderBrush(shader)
}

/**
 * Translucent Windows 11 Mica / Acrylic surface featuring:
 * - Frosted luminosity fill
 * - Diagonal specular glass reflection sweep + top overhead sheen
 * - Cached micro-grain frosted noise overlay (prevents gradient banding)
 * - Optional top-edge accent luminosity glow
 * - Inner beveled highlight hairline + 4-stop specular gradient rim border
 *
 * Uses `drawWithCache` and zero per-card color animators so gradients allocate
 * once per size/theme change for silky 60/90/120fps scrolling on low-RAM devices.
 */
@Composable
fun FluentGlassSurface(
  modifier: Modifier = Modifier,
  shape: Shape = FluentCardShape,
  borderWidth: Dp = 1.dp,
  elevated: Boolean = false,
  accentGlow: Boolean = false,
  alphaOverride: Float? = null,
  borderBrushOverride: Brush? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  val rawSurfaceColor = if (elevated) acrylic.elevatedSurface else acrylic.surface
  val surfaceColor =
    remember(rawSurfaceColor, alphaOverride) {
      if (alphaOverride != null) {
        rawSurfaceColor.copy(alpha = alphaOverride.coerceIn(0f, 1f))
      } else {
        rawSurfaceColor
      }
    }

  val specularBorderBrush =
    remember(
      borderBrushOverride,
      acrylic.specularBorderTop,
      acrylic.specularBorderBottom,
      acrylic.accentColor,
      acrylic.isLight,
      acrylic.isWallpaperTinted,
      accentGlow,
    ) {
      borderBrushOverride
        ?: Brush.linearGradient(
          colors =
            listOf(
              acrylic.specularBorderTop,
              acrylic.specularBorderTop.copy(alpha = acrylic.specularBorderTop.alpha * 0.62f),
              if (accentGlow || acrylic.isWallpaperTinted) {
                acrylic.accentColor.copy(alpha = if (acrylic.isLight) 0.24f else 0.26f)
              } else {
                acrylic.specularBorderTop.copy(alpha = acrylic.specularBorderTop.alpha * 0.26f)
              },
              acrylic.specularBorderBottom,
            ),
          start = Offset.Zero,
          end = Offset(0f, 420f),
        )
    }

  val interactionModifier =
    if (onClick != null) {
      val interactionSource = remember { MutableInteractionSource() }
      Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = acrylic.accentColor.copy(alpha = 0.28f)),
          onClick = onClick,
        )
    } else {
      Modifier
    }

  val isLight = acrylic.isLight
  val topSheen = acrylic.topSheen
  val innerBevel = acrylic.innerBevelHighlight
  val luminosity = acrylic.micaLuminosityTint
  val accentColor = acrylic.accentColor

  Box(
    modifier =
      modifier
        .clip(shape)
        .background(color = surfaceColor, shape = shape)
        .drawWithCache {
          val w = size.width
          val h = size.height

          val luminosityBrush =
            Brush.verticalGradient(
              colors = listOf(luminosity.copy(alpha = luminosity.alpha * 0.72f), Color.Transparent),
              startY = 0f,
              endY = h * 0.68f,
            )
          val sheenBrush =
            Brush.verticalGradient(
              colors =
                listOf(
                  topSheen,
                  topSheen.copy(alpha = topSheen.alpha * 0.30f),
                  Color.Transparent,
                ),
              startY = 0f,
              endY = h * 0.52f,
            )
          val diagonalBrush =
            Brush.linearGradient(
              colors =
                listOf(
                  Color.White.copy(alpha = if (isLight) 0.30f else 0.14f),
                  Color.White.copy(alpha = if (isLight) 0.08f else 0.03f),
                  Color.Transparent,
                ),
              start = Offset.Zero,
              end = Offset(w * 0.74f, h * 0.64f),
            )
          val glowRadius = (w * 0.65f).coerceAtLeast(120f)
          val glowCenter = Offset(w * 0.5f, 0f)
          val glowBrush =
            if (accentGlow) {
              Brush.radialGradient(
                colors =
                  listOf(
                    accentColor.copy(alpha = if (isLight) 0.14f else 0.18f),
                    Color.Transparent,
                  ),
                center = glowCenter,
                radius = glowRadius,
              )
            } else {
              null
            }
          val bevelHeightPx = 1.75.dp.toPx()
          val bevelSize = Size(w, bevelHeightPx)
          val bevelBrush =
            Brush.horizontalGradient(
              colors =
                listOf(
                  Color.Transparent,
                  innerBevel.copy(alpha = innerBevel.alpha * 0.72f),
                  innerBevel,
                  innerBevel.copy(alpha = innerBevel.alpha * 0.72f),
                  Color.Transparent,
                )
            )
          val bottomVignetteBrush =
            if (!isLight) {
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f)),
                startY = h * 0.58f,
                endY = h,
              )
            } else {
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.05f)),
                startY = h * 0.72f,
                endY = h,
              )
            }
          val noiseAlpha = if (isLight) 0.42f else 0.62f

          onDrawBehind {
            drawRect(brush = luminosityBrush)
            drawRect(brush = sheenBrush)
            drawRect(brush = diagonalBrush)
            if (glowBrush != null) {
              drawCircle(brush = glowBrush, center = glowCenter, radius = glowRadius)
            }
            drawRect(brush = CachedMicaNoiseBrush, alpha = noiseAlpha)
            drawRect(brush = bevelBrush, topLeft = Offset.Zero, size = bevelSize)
            drawRect(brush = bottomVignetteBrush)
          }
        }
        .border(border = BorderStroke(borderWidth, specularBorderBrush), shape = shape)
        .then(interactionModifier),
  ) {
    CompositionLocalProvider(LocalContentColor provides acrylic.primaryText) {
      content()
    }
  }
}
