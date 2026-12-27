package com.example.ui.components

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FluentTheme

/** Standard Fluent rounded sheet/card shape. */
val FluentCardShape: Shape = RoundedCornerShape(24.dp)

/** Standard Fluent pill shape for search bars and quick chips. */
val FluentPillShape: Shape = RoundedCornerShape(percent = 50)

/**
 * Lightweight single-pass Windows 11 Mica / Acrylic surface using pre-computed colors
 * with `Modifier.background(...)` + `Modifier.border(...)` for ultra-fast 60fps rendering
 * and minimal GPU overdraw on low-RAM / budget devices.
 */
@Composable
fun FluentGlassSurface(
  modifier: Modifier = Modifier,
  shape: Shape = FluentCardShape,
  borderWidth: Dp = 1.dp,
  elevated: Boolean = false,
  accentGlow: Boolean = false,
  alphaOverride: Float? = null,
  surfaceColorOverride: Color? = null,
  borderBrushOverride: Brush? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  val rawSurfaceColor = if (elevated) acrylic.elevatedSurface else acrylic.surface
  val surfaceColor =
    remember(
      rawSurfaceColor,
      surfaceColorOverride,
      acrylic.micaLuminosityTint,
      acrylic.accentColor,
      acrylic.isLight,
      accentGlow,
      alphaOverride,
    ) {
      if (surfaceColorOverride != null) {
        if (alphaOverride != null) {
          surfaceColorOverride.copy(alpha = alphaOverride.coerceIn(0f, 1f))
        } else {
          surfaceColorOverride
        }
      } else {
        val base =
          if (alphaOverride != null) {
            rawSurfaceColor.copy(alpha = alphaOverride.coerceIn(0f, 1f))
          } else {
            rawSurfaceColor
          }
        val blendedWithLuminosity =
          acrylic.micaLuminosityTint
            .copy(alpha = acrylic.micaLuminosityTint.alpha * 0.28f)
            .compositeOver(base)
        if (accentGlow) {
          acrylic.accentColor
            .copy(alpha = if (acrylic.isLight) 0.05f else 0.07f)
            .compositeOver(blendedWithLuminosity)
        } else {
          blendedWithLuminosity
        }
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

  Box(
    modifier =
      modifier
        .clip(shape)
        .background(color = surfaceColor, shape = shape)
        .border(border = BorderStroke(borderWidth, specularBorderBrush), shape = shape)
        .then(interactionModifier),
  ) {
    CompositionLocalProvider(LocalContentColor provides acrylic.primaryText) {
      content()
    }
  }
}
