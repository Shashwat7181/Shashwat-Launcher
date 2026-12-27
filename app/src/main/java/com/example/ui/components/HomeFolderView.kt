package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.AppInfo
import com.example.data.model.HomeFolder
import com.example.ui.theme.AppIconLabelStyle
import com.example.ui.theme.FluentTheme
import kotlinx.coroutines.launch

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
  start + (stop - start) * fraction

/**
 * Fluent Acrylic frosted folder icon displaying a live 2x2 mini preview of inner apps
 * plus an optional unread notification accent dot when any inner app has active notifications.
 */
@Composable
fun HomeFolderIcon(
  folder: HomeFolder,
  apps: List<AppInfo>,
  iconSize: Dp,
  showLabel: Boolean,
  hasNotificationBadge: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val acrylic = FluentTheme.acrylic
  val clampedSize = iconSize.coerceIn(44.dp, 64.dp)
  val miniApps = apps.take(4)
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by animateFloatAsState(
    targetValue = if (isPressed) 0.90f else 1f,
    animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
    label = "folder_icon_press_scale",
  )

  Column(
    modifier =
      modifier
        .graphicsLayer {
          scaleX = pressScale
          scaleY = pressScale
        }
        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .clip(RoundedCornerShape(16.dp))
        .clickable(
          interactionSource = interactionSource,
          indication = LocalIndication.current,
          onClick = onClick,
        )
        .padding(horizontal = 4.dp, vertical = 4.dp)
        .testTag("home_folder_${folder.id}"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(modifier = Modifier.size(clampedSize)) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .clip(SquircleShape)
            .background(Color.White.copy(alpha = 0.22f))
            .border(1.dp, Color.White.copy(alpha = 0.34f), SquircleShape)
            .padding(6.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          for (r in 0..1) {
            Row(
              modifier = Modifier.fillMaxWidth().weight(1f),
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              for (c in 0..1) {
                val app = miniApps.getOrNull(r * 2 + c)
                val isCircularMini =
                  app != null && !app.hasIconPackOverride && isCircularPreferredIcon(app.packageName, app.label)
                val sysMiniType =
                  app?.takeIf { !it.hasIconPackOverride }?.let { resolveOneUiSystemIcon(it.packageName, it.label) }
                val miniShape = if (isCircularMini) CircleShape else SquircleShape
                val miniBg =
                  when {
                    app == null -> Color.Transparent
                    sysMiniType != null -> Color.Transparent
                    isCircularMini -> Color.White
                    app.isLegacyIcon -> Color(app.edgeColorArgb ?: 0xFFFFFFFFL)
                    else -> Color.Transparent
                  }
                Box(
                  modifier =
                    Modifier.weight(1f)
                      .clip(miniShape)
                      .background(miniBg),
                  contentAlignment = Alignment.Center,
                ) {
                  if (sysMiniType != null) {
                    OneUiSystemIconTile(
                      type = sysMiniType,
                      tilePadding = 4.dp,
                      showLightTileHairline = false,
                    )
                  } else if (app?.icon != null) {
                    if (app.isLegacyIcon) {
                      Image(
                        bitmap = app.icon,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(if (isCircularMini) 1.dp else 2.dp),
                      )
                    } else {
                      val zoom =
                        when {
                          app.hasIconPackOverride -> 1.08f
                          isCircularMini -> 1.36f
                          else -> 1.32f
                        }
                      Image(
                        bitmap = app.icon,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier =
                          Modifier.fillMaxSize().graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                          },
                      )
                    }
                  } else if (app != null) {
                    Text(
                      text = app.label.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                      color = Color.White,
                      fontSize = 9.sp,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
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
              .background(acrylic.accentColor),
        )
      }
    }

    if (showLabel) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = folder.title,
        style = AppIconLabelStyle.copy(shadow = acrylic.iconLabelShadow),
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = clampedSize + 20.dp),
      )
    }
  }
}

/**
 * In-place smart folder overlay that springs open from [originCenterInRoot] to the center
 * of the container and collapses smoothly back toward the folder icon when closed.
 */
@Composable
fun HomeFolderDialog(
  folder: HomeFolder,
  apps: List<AppInfo>,
  iconShape: IconShapeOption,
  unreadCounts: Map<String, Int>,
  onRename: (String) -> Unit,
  onLaunchApp: (AppInfo) -> Unit,
  onRemoveApp: (String) -> Unit,
  onDissolve: () -> Unit,
  onDismiss: () -> Unit,
  originCenterInRoot: Offset? = null,
  containerCenterInRoot: Offset? = null,
) {
  val acrylic = FluentTheme.acrylic
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val progress = remember(folder.id) { Animatable(0f) }
  var isClosing by remember(folder.id) { mutableStateOf(false) }
  var titleDraft by remember(folder.id, folder.title) { mutableStateOf(folder.title) }
  var isEditingTitle by remember(folder.id) { mutableStateOf(false) }
  var menuAppPkg by remember(folder.id) { mutableStateOf<String?>(null) }

  LaunchedEffect(folder.id) {
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    progress.animateTo(
      targetValue = 1f,
      animationSpec = spring(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow,
      ),
    )
  }

  fun closeAnimated(afterClose: (() -> Unit)? = null) {
    if (isClosing) return
    isClosing = true
    menuAppPkg = null
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    scope.launch {
      progress.animateTo(
        targetValue = 0f,
        animationSpec = spring(
          dampingRatio = 0.82f,
          stiffness = Spring.StiffnessMediumLow,
        ),
      )
      afterClose?.invoke()
      onDismiss()
    }
  }

  BackHandler(enabled = true) { closeAnimated() }

  val p = progress.value
  val originDelta =
    if (originCenterInRoot != null && containerCenterInRoot != null) {
      originCenterInRoot - containerCenterInRoot
    } else {
      Offset.Zero
    }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .zIndex(50f)
        .background(Color.Black.copy(alpha = (0.48f * p).coerceIn(0f, 0.48f)))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { closeAnimated() },
        )
        .pointerInput(folder.id) {
          detectVerticalDragGestures { _, _ -> }
        }
        .imePadding()
        .padding(horizontal = 24.dp),
    contentAlignment = Alignment.Center,
  ) {
    FluentGlassSurface(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 420.dp)
          .graphicsLayer {
            val scale = lerpFloat(0.26f, 1f, p)
            scaleX = scale
            scaleY = scale
            translationX = originDelta.x * (1f - p)
            translationY = originDelta.y * (1f - p)
            alpha = p.coerceIn(0f, 1f)
          }
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .testTag("home_folder_dialog"),
      shape = RoundedCornerShape(28.dp),
      elevated = true,
      alphaOverride = if (acrylic.isLight) 0.94f else 0.90f,
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (isEditingTitle) {
            BasicTextField(
              value = titleDraft,
              onValueChange = { titleDraft = it },
              singleLine = true,
              textStyle =
                MaterialTheme.typography.titleLarge.copy(
                  color = acrylic.primaryText,
                  fontWeight = FontWeight.SemiBold,
                ),
              cursorBrush = SolidColor(acrylic.accentColor),
              modifier = Modifier.weight(1f).testTag("folder_title_input"),
            )
            TextButton(
              onClick = {
                val trimmed = titleDraft.trim().ifBlank { "Folder" }
                onRename(trimmed)
                isEditingTitle = false
              },
            ) {
              Text("Save")
            }
          } else {
            Text(
              text = folder.title,
              style = MaterialTheme.typography.titleLarge,
              color = acrylic.primaryText,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { isEditingTitle = true }
                  .padding(vertical = 4.dp),
            )
            IconButton(onClick = { isEditingTitle = true }) {
              Icon(
                Icons.Rounded.Edit,
                contentDescription = "Rename folder",
                tint = acrylic.secondaryText,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          IconButton(onClick = { closeAnimated() }) {
            Icon(Icons.Rounded.Close, contentDescription = "Close folder", tint = acrylic.secondaryText)
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
          columns = GridCells.Fixed(3),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().height(210.dp),
        ) {
          itemsIndexed(apps, key = { _, app -> app.uniqueKey }) { index, app ->
            val stagger = (index * 0.045f).coerceAtMost(0.32f)
            val iconProgress = ((p - stagger) / (1f - stagger)).coerceIn(0f, 1.08f)
            Box(
              modifier =
                Modifier.graphicsLayer {
                  val iconScale = lerpFloat(0.72f, 1f, iconProgress)
                  scaleX = iconScale
                  scaleY = iconScale
                  alpha = iconProgress.coerceIn(0f, 1f)
                },
              contentAlignment = Alignment.Center,
            ) {
              AppIconView(
                label = app.label,
                packageName = app.packageName,
                iconBitmap = app.icon,
                edgeColorArgb = app.edgeColorArgb,
                isLegacyIcon = app.isLegacyIcon,
                hasIconPackOverride = app.hasIconPackOverride,
                iconShape = iconShape,
                iconSize = 52.dp,
                showLabel = true,
                labelColor = acrylic.primaryText,
                hasNotificationBadge = (unreadCounts[app.packageName] ?: 0) > 0,
                onClick = {
                  onLaunchApp(app)
                  closeAnimated()
                },
                onLongClick = { menuAppPkg = app.packageName },
              )
              DropdownMenu(
                expanded = menuAppPkg == app.packageName,
                onDismissRequest = { menuAppPkg = null },
              ) {
                DropdownMenuItem(
                  text = { Text("Remove from Folder") },
                  leadingIcon = { Icon(Icons.Rounded.RemoveCircleOutline, null) },
                  onClick = {
                    onRemoveApp(app.packageName)
                    menuAppPkg = null
                  },
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(
            onClick = { closeAnimated(afterClose = onDissolve) },
            modifier = Modifier.sizeIn(minHeight = 48.dp),
          ) {
            Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Ungroup Folder")
          }
        }
      }
    }
  }
}
