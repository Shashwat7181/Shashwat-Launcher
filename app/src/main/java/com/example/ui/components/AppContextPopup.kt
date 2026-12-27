package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.AppInfo
import com.example.data.model.AppShortcutItem
import com.example.ui.theme.FluentTheme
import com.example.util.LauncherShortcutHelper
import com.example.util.ShortcutQueryResult
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Immutable
data class PopupExtraAction(
  val icon: ImageVector,
  val label: String,
  val testTag: String,
  val onClick: () -> Unit,
)

/**
 * Flagship Pixel / Windows 11 Fluent floating popup menu anchored directly above
 * (or below when near the top edge) a long-pressed app icon.
 *
 * Queries official app shortcuts via [LauncherApps.getShortcuts] on Dispatchers.IO,
 * allows one-tap shortcut launching and pinning directly onto the Home Screen grid,
 * and shows a compact bottom action row for Pin to Dock, App Info, Hide App, and Uninstall.
 */
@Composable
fun AppContextPopup(
  app: AppInfo,
  anchorBoundsInRoot: Rect?,
  onLaunchShortcut: (AppShortcutItem) -> Unit,
  onPinShortcutToHome: (AppShortcutItem) -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onPinToDock: () -> Unit,
  onOpenAppInfo: () -> Unit,
  onHideApp: () -> Unit,
  onUninstallApp: () -> Unit,
  onDismiss: () -> Unit,
  extraActions: List<PopupExtraAction> = emptyList(),
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val acrylic = FluentTheme.acrylic
  val scope = rememberCoroutineScope()

  val progress = remember(app.uniqueKey) { Animatable(0f) }
  var isClosing by remember(app.uniqueKey) { mutableStateOf(false) }
  var isLoadingShortcuts by remember(app.uniqueKey) { mutableStateOf(true) }
  var shortcutResult by remember(app.uniqueKey) { mutableStateOf<ShortcutQueryResult>(ShortcutQueryResult.Empty) }
  var containerSize by remember { mutableStateOf(IntSize.Zero) }
  var cardHeightPx by remember { mutableIntStateOf(0) }

  LaunchedEffect(app.uniqueKey) {
    progress.animateTo(
      targetValue = 1f,
      animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
    )
  }

  LaunchedEffect(app.packageName) {
    isLoadingShortcuts = true
    shortcutResult = LauncherShortcutHelper.queryShortcutsForPackage(context, app.packageName, maxCount = 4)
    isLoadingShortcuts = false
  }

  fun closeAnimated(afterClose: (() -> Unit)? = null) {
    if (isClosing) return
    isClosing = true
    scope.launch {
      progress.animateTo(
        targetValue = 0f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
      )
      afterClose?.invoke()
      onDismiss()
    }
  }

  BackHandler(enabled = true) { closeAnimated() }

  val cardWidthDp = 268.dp
  val cardWidthPx = with(density) { cardWidthDp.roundToPx() }
  val marginPx = with(density) { 16.dp.roundToPx() }
  val gapPx = with(density) { 10.dp.roundToPx() }
  val topSafePx = with(density) { 48.dp.roundToPx() }
  val estCardHeightPx = if (cardHeightPx > 0) cardHeightPx else with(density) { 260.dp.roundToPx() }

  val placeAbove =
    if (anchorBoundsInRoot != null) {
      anchorBoundsInRoot.top - gapPx - estCardHeightPx >= topSafePx
    } else {
      true
    }

  val offsetX =
    if (anchorBoundsInRoot != null && containerSize.width > 0) {
      (anchorBoundsInRoot.center.x - cardWidthPx / 2f)
        .roundToInt()
        .coerceIn(marginPx, (containerSize.width - cardWidthPx - marginPx).coerceAtLeast(marginPx))
    } else if (containerSize.width > 0) {
      ((containerSize.width - cardWidthPx) / 2).coerceAtLeast(marginPx)
    } else {
      marginPx
    }

  val offsetY =
    if (anchorBoundsInRoot != null && containerSize.height > 0) {
      val preferred =
        if (placeAbove) anchorBoundsInRoot.top - gapPx - estCardHeightPx
        else anchorBoundsInRoot.bottom + gapPx
      preferred
        .roundToInt()
        .coerceIn(
          topSafePx,
          (containerSize.height - estCardHeightPx - marginPx).coerceAtLeast(topSafePx),
        )
    } else if (containerSize.height > 0) {
      ((containerSize.height - estCardHeightPx) / 2).coerceAtLeast(topSafePx)
    } else {
      topSafePx
    }

  val p = progress.value
  val pivotY = if (placeAbove) 1f else 0f

  Box(
    modifier =
      Modifier.fillMaxSize()
        .zIndex(60f)
        .onSizeChanged { containerSize = it }
        .background(Color.Black.copy(alpha = (0.28f * p).coerceIn(0f, 0.28f)))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { closeAnimated() },
        ),
  ) {
    FluentGlassSurface(
      modifier =
        Modifier.offset { IntOffset(offsetX, offsetY) }
          .width(cardWidthDp)
          .onSizeChanged { cardHeightPx = it.height }
          .graphicsLayer {
            val scale = 0.85f + (1f - 0.85f) * p
            scaleX = scale
            scaleY = scale
            alpha = p.coerceIn(0f, 1f)
            transformOrigin = TransformOrigin(0.5f, pivotY)
          }
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .testTag("app_context_popup"),
      shape = RoundedCornerShape(24.dp),
      elevated = true,
      alphaOverride = if (acrylic.isLight) 0.96f else 0.92f,
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        // App Title Header
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (app.icon != null) {
            Image(
              bitmap = app.icon,
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(22.dp).clip(CircleShape),
            )
            Spacer(modifier = Modifier.width(8.dp))
          }
          Text(
            text = app.label,
            style = MaterialTheme.typography.titleSmall,
            color = acrylic.primaryText,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
        }

        // Top Section: Official App Shortcuts (LauncherApps.getShortcuts)
        when {
          isLoadingShortcuts -> {
            LinearProgressIndicator(
              color = acrylic.accentColor,
              trackColor = acrylic.primaryText.copy(alpha = 0.10f),
              modifier =
                Modifier.fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 8.dp)
                  .height(3.dp)
                  .clip(FluentPillShape),
            )
          }

          shortcutResult is ShortcutQueryResult.Success -> {
            val shortcuts = (shortcutResult as ShortcutQueryResult.Success).shortcuts
            shortcuts.forEach { shortcut ->
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .clickable {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      closeAnimated { onLaunchShortcut(shortcut) }
                    }
                    .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    .testTag("shortcut_row_${shortcut.shortcutId}"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.size(30.dp)
                      .clip(CircleShape)
                      .background(acrylic.accentColor.copy(alpha = 0.16f)),
                  contentAlignment = Alignment.Center,
                ) {
                  if (shortcut.icon != null) {
                    Image(
                      bitmap = shortcut.icon,
                      contentDescription = null,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Rounded.Shortcut,
                      contentDescription = null,
                      tint = acrylic.accentColor,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = shortcut.label,
                  style = MaterialTheme.typography.bodyMedium,
                  color = acrylic.primaryText,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    closeAnimated { onPinShortcutToHome(shortcut) }
                  },
                  modifier = Modifier.testTag("pin_shortcut_${shortcut.shortcutId}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Pin ${shortcut.label} to Home",
                    tint = acrylic.secondaryText,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }

          shortcutResult is ShortcutQueryResult.RequiresDefaultLauncher -> {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 4.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(acrylic.accentColor.copy(alpha = 0.14f))
                  .clickable { closeAnimated(onRequestDefaultLauncher) }
                  .padding(horizontal = 10.dp, vertical = 10.dp)
                  .testTag("shortcut_default_home_hint"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = acrylic.accentColor,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Set as Default Launcher to unlock App Shortcuts",
                style = MaterialTheme.typography.labelMedium,
                color = acrylic.primaryText,
                lineHeight = 16.sp,
              )
            }
          }

          else -> Unit
        }

        // Optional contextual actions (e.g., Move, Swipe-Up Shortcut, Create Folder, Pin/Remove)
        if (extraActions.isNotEmpty()) {
          HorizontalDivider(
            color = acrylic.divider,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          )
          extraActions.forEach { action ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .sizeIn(minHeight = 44.dp)
                  .clickable { closeAnimated(action.onClick) }
                  .padding(horizontal = 14.dp, vertical = 6.dp)
                  .testTag(action.testTag),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = action.icon,
                contentDescription = null,
                tint = acrylic.secondaryText,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = action.label,
                style = MaterialTheme.typography.bodyMedium,
                color = acrylic.primaryText,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }

        HorizontalDivider(
          color = acrylic.divider,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )

        // Bottom Compact Horizontal Action Row: Pin to Dock, App Info, Hide App, Uninstall
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PopupBottomAction(
            icon = Icons.Rounded.Dock,
            label = "Dock",
            contentDescription = "Pin to Dock",
            testTag = "popup_action_pin_dock",
            onClick = { closeAnimated(onPinToDock) },
          )
          PopupBottomAction(
            icon = Icons.Rounded.Info,
            label = "Info",
            contentDescription = "App Info",
            testTag = "popup_action_app_info",
            onClick = { closeAnimated(onOpenAppInfo) },
          )
          PopupBottomAction(
            icon = Icons.Rounded.VisibilityOff,
            label = "Hide",
            contentDescription = "Hide App",
            testTag = "popup_action_hide",
            onClick = { closeAnimated(onHideApp) },
          )
          PopupBottomAction(
            icon = Icons.Rounded.Delete,
            label = "Remove",
            contentDescription = "Uninstall",
            tint = Color(0xFFE57373),
            testTag = "popup_action_uninstall",
            onClick = { closeAnimated(onUninstallApp) },
          )
        }
      }
    }
  }
}

@Composable
private fun PopupBottomAction(
  icon: ImageVector,
  label: String,
  contentDescription: String,
  testTag: String,
  tint: Color? = null,
  onClick: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  val resolvedTint = tint ?: acrylic.primaryText
  Column(
    modifier =
      Modifier.sizeIn(minWidth = 54.dp, minHeight = 48.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 6.dp, vertical = 6.dp)
        .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = resolvedTint,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = resolvedTint.copy(alpha = 0.88f),
      maxLines = 1,
    )
  }
}
