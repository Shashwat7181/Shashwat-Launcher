package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.model.HomeCustomizationAction
import com.example.ui.theme.FluentTheme

fun HomeCustomizationAction.fluentIcon(): ImageVector =
  when (this) {
    HomeCustomizationAction.WALLPAPER -> Icons.Rounded.Wallpaper
    HomeCustomizationAction.THEMES -> Icons.Rounded.Palette
    HomeCustomizationAction.WIDGETS -> Icons.Rounded.Widgets
    HomeCustomizationAction.HIDDEN -> Icons.Rounded.VisibilityOff
    HomeCustomizationAction.SETTINGS -> Icons.Rounded.Settings
    HomeCustomizationAction.BING_WALLPAPER -> Icons.Rounded.CloudDownload
    HomeCustomizationAction.APP_DRAWER -> Icons.Rounded.Apps
    HomeCustomizationAction.SEARCH -> Icons.Rounded.Search
    HomeCustomizationAction.SLEEP_AOD -> Icons.Rounded.NightsStay
    HomeCustomizationAction.TORCH -> Icons.Rounded.FlashlightOn
    HomeCustomizationAction.HOME_LAYOUT -> Icons.Rounded.GridView
    HomeCustomizationAction.DOCK_SETTINGS -> Icons.Rounded.Dock
    HomeCustomizationAction.GESTURES -> Icons.Rounded.TouchApp
  }

/**
 * In-place Fluent dialog allowing users to reorder or replace any of the 5 buttons
 * shown in the Home Screen long-press customization bar.
 */
@Composable
fun CustomizationBarEditorDialog(
  actions: List<HomeCustomizationAction>,
  initialPickingSlot: Int? = null,
  onMoveSlot: (fromIndex: Int, toIndex: Int) -> Unit,
  onReplaceSlot: (slotIndex: Int, action: HomeCustomizationAction) -> Unit,
  onResetDefault: () -> Unit,
  onDismiss: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  val haptics = LocalHapticFeedback.current
  var pickingSlotIndex by remember(initialPickingSlot) { mutableStateOf(initialPickingSlot) }

  BackHandler(enabled = true) {
    if (pickingSlotIndex != null) {
      pickingSlotIndex = null
    } else {
      onDismiss()
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .zIndex(30f)
        .background(Color.Black.copy(alpha = 0.56f))
        .pointerInput(Unit) {
          detectTapGestures(
            onTap = {
              if (pickingSlotIndex != null) {
                pickingSlotIndex = null
              } else {
                onDismiss()
              }
            },
          )
        }
        .navigationBarsPadding()
        .padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    FluentGlassSurface(
      shape = RoundedCornerShape(26.dp),
      elevated = true,
      accentGlow = true,
      alphaOverride = if (acrylic.isLight) 0.96f else 0.92f,
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 520.dp)
          .heightIn(max = 600.dp)
          .pointerInput(Unit) { detectTapGestures { } }
          .testTag("customization_bar_editor_dialog"),
    ) {
      AnimatedContent(
        targetState = pickingSlotIndex,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "customization_editor_step",
      ) { activePickSlot ->
        if (activePickSlot == null) {
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Customize Quick Bar",
                  style = MaterialTheme.typography.titleMedium,
                  color = acrylic.primaryText,
                  fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "Reorder or replace the 5 Home long-press buttons",
                  style = MaterialTheme.typography.bodySmall,
                  color = acrylic.secondaryText,
                )
              }
              IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("customization_editor_close"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Close editor",
                  tint = acrylic.secondaryText,
                  modifier = Modifier.size(20.dp),
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              actions.forEachIndexed { index, action ->
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(16.dp))
                      .background(
                        if (acrylic.isLight) Color.Black.copy(alpha = 0.04f)
                        else Color.White.copy(alpha = 0.06f)
                      )
                      .border(
                        width = 1.dp,
                        color = acrylic.specularBorderBottom.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                      )
                      .clickable { pickingSlotIndex = index }
                      .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                      .testTag("customization_slot_row_$index"),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier =
                      Modifier.size(38.dp)
                        .clip(CircleShape)
                        .background(acrylic.accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = action.fluentIcon(),
                      contentDescription = action.label,
                      tint = acrylic.accentColor,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "${index + 1}. ${action.label}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = acrylic.primaryText,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = action.description,
                      style = MaterialTheme.typography.labelSmall,
                      color = acrylic.secondaryText,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (index > 0) {
                    IconButton(
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMoveSlot(index, index - 1)
                      },
                      modifier = Modifier.testTag("customization_slot_up_$index"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "Move ${action.label} left",
                        tint = acrylic.secondaryText,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                  if (index < actions.lastIndex) {
                    IconButton(
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMoveSlot(index, index + 1)
                      },
                      modifier = Modifier.testTag("customization_slot_down_$index"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = "Move ${action.label} right",
                        tint = acrylic.secondaryText,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                  IconButton(
                    onClick = { pickingSlotIndex = index },
                    modifier = Modifier.testTag("customization_slot_replace_$index"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.SwapHoriz,
                      contentDescription = "Replace slot ${index + 1}",
                      tint = acrylic.accentColor,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TextButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onResetDefault()
                },
                modifier = Modifier.testTag("customization_editor_reset"),
              ) {
                Text(
                  text = "Reset Default",
                  color = acrylic.secondaryText,
                )
              }
              Button(
                onClick = onDismiss,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = acrylic.accentColor,
                    contentColor = Color.White,
                  ),
                modifier = Modifier.testTag("customization_editor_done"),
              ) {
                Text("Done")
              }
            }
          }
        } else {
          val currentAction = actions.getOrNull(activePickSlot)
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = { pickingSlotIndex = null },
                modifier = Modifier.testTag("customization_picker_back"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = "Back to slots",
                  tint = acrylic.primaryText,
                  modifier = Modifier.size(20.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Replace Slot ${activePickSlot + 1}",
                  style = MaterialTheme.typography.titleMedium,
                  color = acrylic.primaryText,
                  fontWeight = FontWeight.SemiBold,
                )
                if (currentAction != null) {
                  Text(
                    text = "Currently: ${currentAction.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = acrylic.secondaryText,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = acrylic.divider)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
              modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              items(
                items = HomeCustomizationAction.entries,
                key = { it.name },
              ) { candidate ->
                val existingSlot = actions.indexOf(candidate)
                val isCurrent = existingSlot == activePickSlot
                val isInOtherSlot = existingSlot >= 0 && !isCurrent

                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(14.dp))
                      .background(
                        if (isCurrent) acrylic.accentColor.copy(alpha = 0.16f)
                        else if (acrylic.isLight) Color.Black.copy(alpha = 0.03f)
                        else Color.White.copy(alpha = 0.05f)
                      )
                      .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onReplaceSlot(activePickSlot, candidate)
                        pickingSlotIndex = null
                      }
                      .padding(horizontal = 12.dp, vertical = 10.dp)
                      .testTag("customization_pick_${candidate.name.lowercase()}"),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier =
                      Modifier.size(38.dp)
                        .clip(CircleShape)
                        .background(
                          if (isCurrent) acrylic.accentColor.copy(alpha = 0.24f)
                          else acrylic.accentColor.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = candidate.fluentIcon(),
                      contentDescription = candidate.label,
                      tint = acrylic.accentColor,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = candidate.label,
                      style = MaterialTheme.typography.bodyMedium,
                      color = acrylic.primaryText,
                      fontWeight = FontWeight.Medium,
                    )
                    Text(
                      text = candidate.description,
                      style = MaterialTheme.typography.labelSmall,
                      color = acrylic.secondaryText,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  when {
                    isCurrent -> {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Current selection",
                        tint = acrylic.accentColor,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                    isInOtherSlot -> {
                      Text(
                        text = "Swap #${existingSlot + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = acrylic.accentColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier =
                          Modifier.clip(FluentPillShape)
                            .background(acrylic.accentColor.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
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
  }
}
