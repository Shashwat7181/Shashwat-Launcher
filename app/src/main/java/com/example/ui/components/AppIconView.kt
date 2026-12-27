package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppIconLabelStyle
import com.example.ui.theme.FluentTheme
import com.example.ui.theme.FluentUiFontFamily
import com.example.util.AppLaunchAnimator
import com.example.util.WallpaperColorExtractor

/**
 * Four icon mask shapes matching Microsoft Launcher customization options.
 */
enum class IconShapeOption(val displayName: String) {
  SYSTEM_DEFAULT("System"),
  CIRCLE("Circle"),
  SQUIRCLE("Squircle"),
  TEARDROP("Teardrop"),
}

/** Smooth Samsung One UI 7 Super-Squircle mask (~36% continuous corner radius). */
val SquircleShape: Shape = RoundedCornerShape(percent = 36)

/** Classic Microsoft / Android teardrop mask with a crisp lower-right corner. */
val TeardropShape: Shape =
  RoundedCornerShape(
    topStartPercent = 50,
    topEndPercent = 50,
    bottomStartPercent = 50,
    bottomEndPercent = 12,
  )

fun IconShapeOption.toComposeShape(): Shape =
  when (this) {
    IconShapeOption.SYSTEM_DEFAULT -> SquircleShape
    IconShapeOption.CIRCLE -> CircleShape
    IconShapeOption.SQUIRCLE -> SquircleShape
    IconShapeOption.TEARDROP -> TeardropShape
  }

internal fun isCircularPreferredIcon(packageName: String?, label: String): Boolean {
  val pkg = packageName?.trim()?.lowercase().orEmpty()
  if (pkg == "com.android.chrome" || pkg.startsWith("com.chrome.")) return true
  return label.trim().equals("Chrome", ignoreCase = true)
}

/**
 * Converts an Android [Drawable] to a bounded [ImageBitmap] once and caches it
 * alongside its edge color so app grids scroll smoothly on low-RAM devices.
 */
private fun drawableToBoundedBitmapWithEdge(
  drawable: Drawable,
  targetSizePx: Int,
): Triple<ImageBitmap, Boolean, Long> {
  val size = targetSizePx.coerceIn(48, 256)
  val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bitmap)
  val isAdaptive =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
      val bg = drawable.background
      val fg = drawable.foreground
      if (bg != null || fg != null) {
        bg?.let {
          val prev = it.copyBounds()
          it.setBounds(0, 0, size, size)
          it.draw(canvas)
          it.bounds = prev
        }
        fg?.let {
          val prev = it.copyBounds()
          it.setBounds(0, 0, size, size)
          it.draw(canvas)
          it.bounds = prev
        }
        true
      } else {
        val previousBounds = drawable.copyBounds()
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        drawable.bounds = previousBounds
        false
      }
    } else {
      val previousBounds = drawable.copyBounds()
      drawable.setBounds(0, 0, size, size)
      drawable.draw(canvas)
      drawable.bounds = previousBounds
      false
    }
  val (transparentEdge, edgeColor) = WallpaperColorExtractor.analyzeIconEdge(bitmap)
  val isLegacy = if (isAdaptive) false else transparentEdge
  return Triple(bitmap.asImageBitmap(), isLegacy, edgeColor)
}

/**
 * Reusable launcher app icon with adaptive edge-tinted uniform masking, dynamic scaling
 * (44.dp..64.dp), optional soft contact elevation shadow, lively spring press-scale bounce
 * (0.88f), and crisp shadowed single-line labels.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconView(
  label: String,
  modifier: Modifier = Modifier,
  packageName: String? = null,
  iconDrawable: Drawable? = null,
  iconBitmap: ImageBitmap? = null,
  edgeColorArgb: Long? = null,
  isLegacyIcon: Boolean = false,
  hasIconPackOverride: Boolean = false,
  showElevationShadow: Boolean = false,
  iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
  iconSize: Dp = 52.dp,
  showLabel: Boolean = true,
  labelColor: Color = Color.White,
  hasNotificationBadge: Boolean = false,
  hasSwipeShortcut: Boolean = false,
  badgeColor: Color? = null,
  highlightQuery: String = "",
  testTag: String? = null,
  enableBuiltInClick: Boolean = true,
  isExternallyPressed: Boolean = false,
  onClick: () -> Unit = {},
  onLongClick: (() -> Unit)? = null,
) {
  val acrylic = FluentTheme.acrylic
  val clampedSize = iconSize.coerceIn(44.dp, 64.dp)
  val isCircularChrome =
    remember(packageName, label, hasIconPackOverride) {
      !hasIconPackOverride && isCircularPreferredIcon(packageName, label)
    }
  val systemIconType =
    remember(packageName, label, hasIconPackOverride) {
      if (hasIconPackOverride) null else resolveOneUiSystemIcon(packageName, label)
    }
  val maskShape = if (isCircularChrome) CircleShape else iconShape.toComposeShape()
  val density = LocalDensity.current
  val targetPx = remember(clampedSize, density) { with(density) { clampedSize.roundToPx() } }

  val resolvedDrawableData =
    remember(iconBitmap, iconDrawable, targetPx) {
      if (iconBitmap == null && iconDrawable != null) {
        drawableToBoundedBitmapWithEdge(iconDrawable, targetPx)
      } else {
        null
      }
    }
  val resolvedBitmap = iconBitmap ?: resolvedDrawableData?.first
  val resolvedLegacy = if (iconBitmap != null) isLegacyIcon else (resolvedDrawableData?.second ?: false)
  val resolvedEdgeColor =
    remember(edgeColorArgb, resolvedDrawableData, resolvedBitmap, isCircularChrome) {
      if (isCircularChrome) {
        Color.White
      } else {
        val argb = edgeColorArgb ?: resolvedDrawableData?.third
        val sampled = if (argb != null) Color(argb) else Color.White
        if (sampled.alpha < 0.99f) Color.White else sampled
      }
    }

  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isInteractionPressed by interactionSource.collectIsPressedAsState()
  val isPressed = isInteractionPressed || isExternallyPressed
  val layoutCoordsHolder = remember { arrayOfNulls<LayoutCoordinates>(1) }

  val pressScale =
    animateFloatAsState(
      targetValue = if (isPressed) 0.88f else 1f,
      animationSpec =
        spring(
          dampingRatio = 0.7f,
          stiffness = Spring.StiffnessMedium,
        ),
      label = "app_icon_press_scale",
    )

  val fallbackTint =
    remember(label, acrylic.accentColor) {
      Brush.linearGradient(
        colors = listOf(acrylic.accentColor, acrylic.accent.primary.copy(alpha = 0.85f))
      )
    }

  val clickModifier =
    if (enableBuiltInClick) {
      Modifier.combinedClickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = false, radius = clampedSize * 0.72f),
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          val bounds = layoutCoordsHolder[0]?.takeIf { it.isAttached }?.boundsInRoot()
          AppLaunchAnimator.captureSourceBounds(bounds)
          onClick()
        },
        onLongClick = onLongClick,
      )
    } else {
      Modifier
    }

  Column(
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .onPlaced { coords -> layoutCoordsHolder[0] = coords }
        .clip(RoundedCornerShape(16.dp))
        .then(clickModifier)
        .graphicsLayer {
          val s = pressScale.value
          scaleX = s
          scaleY = s
        }
        .padding(horizontal = 4.dp, vertical = 4.dp)
        .semantics { contentDescription = label },
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier.size(clampedSize),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .then(
              if (showElevationShadow) {
                Modifier.shadow(
                  elevation = 2.5.dp,
                  shape = maskShape,
                  clip = false,
                  ambientColor = Color.Black.copy(alpha = 0.24f),
                  spotColor = Color.Black.copy(alpha = 0.30f),
                )
              } else {
                Modifier
              }
            )
            .clip(maskShape)
            .background(
              when {
                systemIconType != null -> Color.Transparent
                resolvedBitmap != null -> resolvedEdgeColor
                else -> Color.Transparent
              }
            ),
        contentAlignment = Alignment.Center,
      ) {
        if (systemIconType != null) {
          OneUiSystemIconTile(
            type = systemIconType,
            tilePadding = (clampedSize * 0.22f).coerceAtLeast(10.dp),
            shape = maskShape,
          )
        } else if (resolvedBitmap != null) {
          if (resolvedLegacy) {
            val innerPadding =
              if (isCircularChrome) 2.dp else (clampedSize * 0.11f).coerceAtLeast(5.dp)
            Image(
              bitmap = resolvedBitmap,
              contentDescription = null,
              modifier = Modifier.fillMaxSize().padding(innerPadding),
              contentScale = ContentScale.Fit,
            )
          } else {
            val adaptiveZoom =
              when {
                hasIconPackOverride -> 1.08f
                isCircularChrome -> 1.36f
                else -> 1.32f
              }
            Image(
              bitmap = resolvedBitmap,
              contentDescription = null,
              modifier =
                Modifier.fillMaxSize().graphicsLayer {
                  scaleX = adaptiveZoom
                  scaleY = adaptiveZoom
                },
              contentScale = ContentScale.Crop,
            )
          }
          if (!isCircularChrome && resolvedEdgeColor.luminance() > 0.92f) {
            Box(
              modifier =
                Modifier.fillMaxSize().border(0.75.dp, Color.Black.copy(alpha = 0.08f), maskShape)
            )
          }
        } else {
          Box(
            modifier =
              Modifier.fillMaxSize()
                .clip(maskShape)
                .background(fallbackTint),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A",
              color = Color.White,
              fontFamily = FluentUiFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = (clampedSize.value * 0.4f).sp,
            )
          }
        }
      }

      if (hasNotificationBadge) {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(top = 2.dp, end = 2.dp)
              .size(10.dp)
              .clip(CircleShape)
              .background(badgeColor ?: acrylic.accentColor),
        )
      }

      if (hasSwipeShortcut) {
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowUp,
          contentDescription = "Swipe up shortcut assigned",
          tint = Color.White.copy(alpha = 0.92f),
          modifier =
            Modifier.align(Alignment.TopCenter)
              .padding(top = 1.dp)
              .size(14.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.42f)),
        )
      }
    }

    if (showLabel) {
      val accentColor = acrylic.accentColor
      val displayLabel =
        remember(label, highlightQuery, accentColor) {
          val q = highlightQuery.trim()
          if (q.isEmpty()) {
            null
          } else {
            buildAnnotatedString {
              append(label)
              var startIndex = 0
              while (startIndex < label.length) {
                val matchIndex = label.indexOf(q, startIndex = startIndex, ignoreCase = true)
                if (matchIndex < 0) break
                addStyle(
                  style = SpanStyle(color = accentColor, fontWeight = FontWeight.Bold),
                  start = matchIndex,
                  end = matchIndex + q.length,
                )
                startIndex = matchIndex + q.length
              }
            }
          }
        }
      Spacer(modifier = Modifier.height(6.dp))
      if (displayLabel != null) {
        Text(
          text = displayLabel,
          style = AppIconLabelStyle.copy(shadow = acrylic.iconLabelShadow),
          color = labelColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier.widthIn(max = clampedSize + 20.dp),
        )
      } else {
        Text(
          text = label,
          style = AppIconLabelStyle.copy(shadow = acrylic.iconLabelShadow),
          color = labelColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier.widthIn(max = clampedSize + 20.dp),
        )
      }
    }
  }
}
