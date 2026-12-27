package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppInfo
import com.example.ui.theme.FluentTheme

/**
 * Signature Microsoft Launcher expandable dock with a centered pill drag handle,
 * Row 1 (5 primary apps), and a spring-animated Fluent drawer revealing Row 2
 * (5 extra shortcut apps), Quick Hardware Toggles, and a live System Brightness slider.
 */
@Composable
fun ExpandableDock(
  primaryApps: List<AppInfo>,
  secondaryApps: List<AppInfo>,
  isExpanded: Boolean,
  expandableEnabled: Boolean = true,
  onExpandedChange: (Boolean) -> Unit,
  iconShape: IconShapeOption,
  iconSize: Dp,
  glassOpacity: Float,
  isTorchOn: Boolean,
  isAutoRotateOn: Boolean,
  brightnessLevel: Int,
  hasWriteSettingsPermission: Boolean,
  unreadCounts: Map<String, Int> = emptyMap(),
  swipeUpShortcuts: Map<String, String> = emptyMap(),
  onSwipeUpShortcut: (String) -> Boolean = { false },
  onAppClick: (AppInfo) -> Unit,
  onAppLongClick: (AppInfo) -> Unit,
  onAppLongClickWithBounds: ((AppInfo, Rect?) -> Unit)? = null,
  onWifiClick: () -> Unit,
  onBluetoothClick: () -> Unit,
  onTorchClick: () -> Unit,
  onAutoRotateClick: () -> Unit,
  onBrightnessChange: (Int) -> Unit,
  onRequestWriteSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val acrylic = FluentTheme.acrylic
  val haptics = LocalHapticFeedback.current
  val dockIconSize = (iconSize - 2.dp).coerceIn(44.dp, 54.dp)
  var dragAccumulator by remember { mutableFloatStateOf(0f) }
  val dockIconCoords = remember { mutableMapOf<String, LayoutCoordinates>() }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
        .navigationBarsPadding()
        .padding(bottom = 8.dp)
        .drawWithCache {
          val shadowCenter = Offset(size.width * 0.5f, size.height * 0.92f)
          val shadowRadius = (size.width * 0.54f).coerceAtLeast(100f)
          val shadowBrush =
            Brush.radialGradient(
              colors =
                listOf(
                  Color.Black.copy(alpha = if (acrylic.isLight) 0.24f else 0.44f),
                  Color.Transparent,
                ),
              center = shadowCenter,
              radius = shadowRadius,
            )
          val ovalTopLeft = Offset(size.width * 0.04f, size.height * 0.54f)
          val ovalSize = androidx.compose.ui.geometry.Size(size.width * 0.92f, size.height * 0.56f)
          onDrawBehind {
            drawOval(
              brush = shadowBrush,
              topLeft = ovalTopLeft,
              size = ovalSize,
            )
          }
        },
  ) {
    FluentGlassSurface(
      modifier =
        Modifier.fillMaxWidth()
          .testTag("expandable_dock")
          .pointerInput(isExpanded, expandableEnabled) {
            if (!expandableEnabled) return@pointerInput
            detectVerticalDragGestures(
              onDragStart = { dragAccumulator = 0f },
              onDragEnd = {
                if (dragAccumulator < -45f && !isExpanded) {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onExpandedChange(true)
                } else if (dragAccumulator > 45f && isExpanded) {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onExpandedChange(false)
                }
                dragAccumulator = 0f
              },
              onVerticalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
            )
          },
      shape = RoundedCornerShape(26.dp),
      borderWidth = 1.25.dp,
      elevated = true,
      accentGlow = true,
      alphaOverride = glassOpacity.coerceIn(0.30f, 0.92f),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (expandableEnabled) {
          val chevronRotation by
            animateFloatAsState(
              targetValue = if (isExpanded) 180f else 0f,
              animationSpec =
                spring(
                  dampingRatio = 0.72f,
                  stiffness = Spring.StiffnessMedium,
                ),
              label = "dock_chevron_rotation",
            )
          // Centered rotating pill-chevron drag handle with accessible touch height
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .sizeIn(minHeight = 32.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onExpandedChange(!isExpanded)
                }
                .testTag("dock_handle")
                .semantics {
                  contentDescription = if (isExpanded) "Collapse dock" else "Expand dock"
                },
            contentAlignment = Alignment.Center,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier =
                Modifier.clip(FluentPillShape)
                  .background(acrylic.primaryText.copy(alpha = 0.10f))
                  .padding(horizontal = 12.dp, vertical = 2.dp),
            ) {
              Box(
                modifier =
                  Modifier.width(22.dp)
                    .height(3.dp)
                    .clip(FluentPillShape)
                    .background(acrylic.primaryText.copy(alpha = 0.36f)),
              )
              Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = null,
                tint = acrylic.primaryText.copy(alpha = 0.72f),
                modifier =
                  Modifier.size(16.dp).graphicsLayer {
                    rotationZ = chevronRotation
                  },
              )
            }
          }
        } else {
          Spacer(modifier = Modifier.height(6.dp))
        }

        // Row 1: 5 Primary Dock Apps
        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          primaryApps.take(5).forEach { app ->
            val hasShortcut = swipeUpShortcuts.containsKey(app.packageName)
            var iconDragY by remember(app.packageName) { mutableFloatStateOf(0f) }
            AppIconView(
              label = app.label,
              packageName = app.packageName,
              iconBitmap = app.icon,
              edgeColorArgb = app.edgeColorArgb,
              isLegacyIcon = app.isLegacyIcon,
              hasIconPackOverride = app.hasIconPackOverride,
              showElevationShadow = true,
              iconShape = iconShape,
              iconSize = dockIconSize,
              showLabel = false,
              labelColor = acrylic.primaryText,
              hasNotificationBadge = (unreadCounts[app.packageName] ?: 0) > 0,
              hasSwipeShortcut = hasShortcut,
              testTag = "dock_primary_${app.packageName}",
              onClick = { onAppClick(app) },
              onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (onAppLongClickWithBounds != null) {
                  val bounds = dockIconCoords["p:${app.packageName}"]?.takeIf { it.isAttached }?.boundsInRoot()
                  onAppLongClickWithBounds(app, bounds)
                } else {
                  onAppLongClick(app)
                }
              },
              modifier =
                Modifier.weight(1f)
                  .onPlaced { coords ->
                    dockIconCoords["p:${app.packageName}"] = coords
                  }
                  .pointerInput(app.packageName, hasShortcut) {
                  if (!hasShortcut) return@pointerInput
                  detectVerticalDragGestures(
                    onDragStart = { iconDragY = 0f },
                    onDragEnd = {
                      if (iconDragY < -36f) {
                        onSwipeUpShortcut(app.packageName)
                      }
                      iconDragY = 0f
                    },
                    onVerticalDrag = { _, dragAmount -> iconDragY += dragAmount },
                  )
                },
            )
          }
        }

        // Expandable Tray: Row 2 + Hardware Toggles + Brightness Slider
        AnimatedVisibility(
          visible = expandableEnabled && isExpanded,
          enter =
            expandVertically(
              animationSpec =
                spring(
                  dampingRatio = Spring.DampingRatioMediumBouncy,
                  stiffness = Spring.StiffnessMediumLow,
                )
            ) + fadeIn(animationSpec = tween(200)),
          exit =
            shrinkVertically(
              animationSpec =
                spring(
                  dampingRatio = Spring.DampingRatioNoBouncy,
                  stiffness = Spring.StiffnessMedium,
                )
            ) + fadeOut(animationSpec = tween(140)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
          ) {
            if (secondaryApps.isNotEmpty()) {
              HorizontalDivider(
                color = acrylic.divider,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              )
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                secondaryApps.take(5).forEach { app ->
                  val hasShortcut = swipeUpShortcuts.containsKey(app.packageName)
                  AppIconView(
                    label = app.label,
                    packageName = app.packageName,
                    iconBitmap = app.icon,
                    edgeColorArgb = app.edgeColorArgb,
                    isLegacyIcon = app.isLegacyIcon,
                    hasIconPackOverride = app.hasIconPackOverride,
                    showElevationShadow = true,
                    iconShape = iconShape,
                    iconSize = (dockIconSize - 4.dp).coerceIn(44.dp, 50.dp),
                    showLabel = true,
                    labelColor = acrylic.primaryText,
                    hasNotificationBadge = (unreadCounts[app.packageName] ?: 0) > 0,
                    hasSwipeShortcut = hasShortcut,
                    testTag = "dock_secondary_${app.packageName}",
                    onClick = { onAppClick(app) },
                    onLongClick = {
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      if (onAppLongClickWithBounds != null) {
                        val bounds = dockIconCoords["s:${app.packageName}"]?.takeIf { it.isAttached }?.boundsInRoot()
                        onAppLongClickWithBounds(app, bounds)
                      } else {
                        onAppLongClick(app)
                      }
                    },
                    modifier =
                      Modifier.weight(1f).onPlaced { coords ->
                        dockIconCoords["s:${app.packageName}"] = coords
                      },
                  )
                }
              }
            }

            HorizontalDivider(
              color = acrylic.divider,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            )

            // Quick Hardware Toggles
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
              horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
              DockQuickToggle(
                icon = Icons.Rounded.Wifi,
                label = "Wi-Fi",
                active = false,
                testTag = "dock_toggle_wifi",
                onClick = onWifiClick,
                modifier = Modifier.weight(1f),
              )
              DockQuickToggle(
                icon = Icons.Rounded.Bluetooth,
                label = "Bluetooth",
                active = false,
                testTag = "dock_toggle_bluetooth",
                onClick = onBluetoothClick,
                modifier = Modifier.weight(1f),
              )
              DockQuickToggle(
                icon = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                label = if (isTorchOn) "Torch On" else "Torch",
                active = isTorchOn,
                testTag = "dock_toggle_torch",
                onClick = onTorchClick,
                modifier = Modifier.weight(1f),
              )
              DockQuickToggle(
                icon = Icons.Rounded.ScreenRotation,
                label = "Rotate",
                active = isAutoRotateOn,
                testTag = "dock_toggle_rotate",
                onClick = onAutoRotateClick,
                modifier = Modifier.weight(1f),
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live System Brightness Slider
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.BrightnessLow,
                contentDescription = "Screen brightness",
                tint = acrylic.primaryText,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Slider(
                value = brightnessLevel.toFloat(),
                onValueChange = { onBrightnessChange(it.toInt()) },
                valueRange = 10f..255f,
                colors =
                  SliderDefaults.colors(
                    thumbColor = acrylic.accentColor,
                    activeTrackColor = acrylic.accentColor,
                    inactiveTrackColor = acrylic.primaryText.copy(alpha = 0.22f),
                  ),
                modifier = Modifier.weight(1f).testTag("dock_brightness_slider"),
              )
              if (!hasWriteSettingsPermission) {
                TextButton(
                  onClick = onRequestWriteSettings,
                  modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("dock_brightness_allow_button"),
                ) {
                  Text(
                    text = "Allow",
                    color = acrylic.accentColor,
                    style = MaterialTheme.typography.labelLarge,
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

@Composable
private fun DockQuickToggle(
  icon: ImageVector,
  label: String,
  active: Boolean,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val acrylic = FluentTheme.acrylic
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.90f else 1f,
      animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
      label = "dock_toggle_scale",
    )
  val pillColor by
    animateColorAsState(
      targetValue = if (active) acrylic.accentColor else acrylic.primaryText.copy(alpha = 0.12f),
      animationSpec = tween(180),
      label = "dock_toggle_bg",
    )
  val iconTint by
    animateColorAsState(
      targetValue = if (active) Color.White else acrylic.primaryText,
      animationSpec = tween(180),
      label = "dock_toggle_tint",
    )

  Column(
    modifier =
      modifier
        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .graphicsLayer {
          scaleX = pressScale
          scaleY = pressScale
        }
        .clip(RoundedCornerShape(14.dp))
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
          },
        )
        .padding(vertical = 4.dp)
        .testTag(testTag)
        .semantics { contentDescription = label },
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier.size(44.dp).clip(CircleShape).background(pillColor),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(22.dp),
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = label,
      color = acrylic.secondaryText,
      fontSize = 11.sp,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
