package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FluentTheme

/** Standard Fluent rounded sheet/card shape. */
val FluentCardShape: Shape = RoundedCornerShape(24.dp)

/** Standard Fluent pill shape for search bars and quick chips. */
val FluentPillShape: Shape = RoundedCornerShape(percent = 50)

/**
 * Translucent Windows 11 / Microsoft Fluent Acrylic surface with animated alpha blending,
 * inner top specular sheen, subtle bottom depth shade, and a vertical gradient rim border
 * that catches light like beveled glass.
 *
 * Avoids heavy GPU RenderEffect blurs to stay fast and cool on low-RAM devices.
 */
@Composable
fun FluentGlassSurface(
  modifier: Modifier = Modifier,
  shape: Shape = FluentCardShape,
  borderWidth: Dp = 1.dp,
  elevated: Boolean = false,
  alphaOverride: Float? = null,
  borderBrushOverride: Brush? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  val rawSurfaceColor = if (elevated) acrylic.elevatedSurface else acrylic.surface
  val targetSurfaceColor =
    if (alphaOverride != null) {
      rawSurfaceColor.copy(alpha = alphaOverride.coerceIn(0f, 1f))
    } else {
      rawSurfaceColor
    }

  val animatedSurface by
    animateColorAsState(
      targetValue = targetSurfaceColor,
      animationSpec = tween(durationMillis = 220),
      label = "fluent_acrylic_surface",
    )
  val animatedRimTop by
    animateColorAsState(
      targetValue = acrylic.specularBorderTop,
      animationSpec = tween(durationMillis = 220),
      label = "fluent_acrylic_rim_top",
    )
  val animatedRimBottom by
    animateColorAsState(
      targetValue = acrylic.specularBorderBottom,
      animationSpec = tween(durationMillis = 220),
      label = "fluent_acrylic_rim_bottom",
    )
  val animatedSheen by
    animateColorAsState(
      targetValue = acrylic.topSheen,
      animationSpec = tween(durationMillis = 220),
      label = "fluent_acrylic_sheen",
    )

  val specularBorderBrush =
    borderBrushOverride
      ?: Brush.verticalGradient(
        colors =
          listOf(
            animatedRimTop,
            animatedRimTop.copy(alpha = (animatedRimTop.alpha * 0.42f)),
            animatedRimBottom,
          )
      )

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
        .background(color = animatedSurface, shape = shape)
        .drawBehind {
          // Top specular sheen catching overhead light
          drawRect(
            brush =
              Brush.verticalGradient(
                colors = listOf(animatedSheen, Color.Transparent),
                startY = 0f,
                endY = size.height * 0.45f,
              )
          )
          // Subtle bottom depth grounding inside the glass slab
          if (!acrylic.isLight) {
            drawRect(
              brush =
                Brush.verticalGradient(
                  colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.14f)),
                  startY = size.height * 0.65f,
                  endY = size.height,
                )
            )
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
