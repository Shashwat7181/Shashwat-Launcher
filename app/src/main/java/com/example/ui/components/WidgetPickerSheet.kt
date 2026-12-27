package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.WeatherState
import com.example.ui.theme.FluentTheme
import com.example.util.LauncherWidgetHost
import com.example.util.WidgetPickerItem
import com.example.util.WidgetProviderGroup

/**
 * Fluent Acrylic bottom sheet listing the built-in Live Weather widget and all installed
 * Android AppWidgets grouped by app name.
 */
@Composable
fun WidgetPickerSheet(
  widgetHost: LauncherWidgetHost,
  weatherState: WeatherState,
  configuredWeatherCity: String,
  isWeatherOnHome: Boolean,
  onToggleWeatherOnHome: () -> Unit,
  onSelectWidget: (WidgetPickerItem) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val acrylic = FluentTheme.acrylic

  var isLoading by remember { mutableStateOf(true) }
  var groups by remember { mutableStateOf<List<WidgetProviderGroup>>(emptyList()) }
  var searchQuery by remember { mutableStateOf("") }

  val slideProgress = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    slideProgress.animateTo(
      targetValue = 1f,
      animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
    )
  }

  LaunchedEffect(widgetHost) {
    isLoading = true
    groups = widgetHost.loadInstalledWidgetGroups(context)
    isLoading = false
  }

  val filteredGroups by remember {
    derivedStateOf {
      val q = searchQuery.trim()
      if (q.isEmpty()) {
        groups
      } else {
        groups.mapNotNull { group ->
          if (group.appLabel.contains(q, ignoreCase = true)) {
            group
          } else {
            val matchingWidgets =
              group.widgets.filter { it.widgetTitle.contains(q, ignoreCase = true) }
            if (matchingWidgets.isEmpty()) null else group.copy(widgets = matchingWidgets)
          }
        }
      }
    }
  }

  val showWeatherOption =
    remember(searchQuery) {
      val q = searchQuery.trim()
      q.isEmpty() ||
        "weather".contains(q, ignoreCase = true) ||
        "live weather".contains(q, ignoreCase = true) ||
        "shashwat".contains(q, ignoreCase = true) ||
        "forecast".contains(q, ignoreCase = true)
    }

  BackHandler(enabled = true) { onDismiss() }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .zIndex(70f)
        .background(Color.Black.copy(alpha = 0.45f * slideProgress.value))
        .clickable(onClick = onDismiss)
        .testTag("widget_picker_backdrop"),
    contentAlignment = Alignment.BottomCenter,
  ) {
    FluentGlassSurface(
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
      elevated = true,
      alphaOverride = 0.94f,
      modifier =
        Modifier.fillMaxWidth()
          .fillMaxHeight(0.84f)
          .graphicsLayer {
            translationY = (1f - slideProgress.value) * 600f
          }
          .clickable(enabled = false, onClick = {})
          .testTag("widget_picker_sheet"),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
      ) {
        // Drag handle pill
        Box(
          modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.width(40.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(acrylic.secondaryText.copy(alpha = 0.45f)),
          )
        }

        // Header
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Widgets,
            contentDescription = null,
            tint = acrylic.accentColor,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Widgets",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
              color = acrylic.primaryText,
            )
            Text(
              text =
                if (isLoading) "Loading installed widgets..."
                else "${groups.sumOf { it.widgets.size }} widgets from ${groups.size} apps",
              style = MaterialTheme.typography.bodySmall,
              color = acrylic.secondaryText,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("widget_picker_close_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Close widgets picker",
              tint = acrylic.primaryText,
            )
          }
        }

        // Search Filter Pill
        FluentGlassSurface(
          shape = FluentPillShape,
          alphaOverride = 0.55f,
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp)
              .height(48.dp)
              .testTag("widget_picker_search"),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = acrylic.accentColor,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
              if (searchQuery.isEmpty()) {
                Text(
                  text = "Search widgets or apps...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = acrylic.secondaryText,
                )
              }
              BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = acrylic.primaryText),
                cursorBrush = SolidColor(acrylic.accentColor),
                modifier = Modifier.fillMaxWidth(),
              )
            }
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { searchQuery = "" },
                modifier = Modifier.testTag("widget_picker_clear_search"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Clear search",
                  tint = acrylic.secondaryText,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        when {
          isLoading -> {
            Box(
              modifier = Modifier.fillMaxWidth().weight(1f),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(
                color = acrylic.accentColor,
                modifier = Modifier.size(34.dp),
              )
            }
          }

          filteredGroups.isEmpty() && !showWeatherOption -> {
            Box(
              modifier = Modifier.fillMaxWidth().weight(1f).padding(32.dp),
              contentAlignment = Alignment.Center,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Rounded.Widgets,
                  contentDescription = null,
                  tint = acrylic.secondaryText.copy(alpha = 0.6f),
                  modifier = Modifier.size(44.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = if (searchQuery.isBlank()) "No widgets found" else "No matching widgets",
                  style = MaterialTheme.typography.titleMedium,
                  color = acrylic.primaryText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    if (searchQuery.isBlank()) "Installed apps that provide widgets will appear here."
                    else "Try a different app or widget name.",
                  style = MaterialTheme.typography.bodySmall,
                  color = acrylic.secondaryText,
                )
              }
            }
          }

          else -> {
            LazyColumn(
              modifier = Modifier.fillMaxWidth().weight(1f),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 4.dp),
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              if (showWeatherOption) {
                item(key = "builtin_shashwat_weather") {
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Box(
                        modifier =
                          Modifier.size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(acrylic.accentColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = "SM",
                          style = MaterialTheme.typography.labelSmall,
                          color = acrylic.accentColor,
                          fontWeight = FontWeight.Bold,
                          fontSize = 10.sp,
                        )
                      }
                      Spacer(modifier = Modifier.width(10.dp))
                      Text(
                        text = "Shashwat Launcher",
                        style =
                          MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = acrylic.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      Text(
                        text = "Built-in",
                        style = MaterialTheme.typography.labelSmall,
                        color = acrylic.accentColor,
                        modifier =
                          Modifier.clip(FluentPillShape)
                            .background(acrylic.accentColor.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                    WeatherWidgetPickerOptionCard(
                      weatherState = weatherState,
                      configuredCity = configuredWeatherCity,
                      isAddedOnHome = isWeatherOnHome,
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleWeatherOnHome()
                      },
                    )
                  }
                }
              }

              items(items = filteredGroups, key = { it.packageName }) { group ->
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  // App Group Header
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (group.appIcon != null) {
                      Image(
                        bitmap = group.appIcon,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(26.dp).clip(RoundedCornerShape(7.dp)),
                      )
                    } else {
                      Box(
                        modifier =
                          Modifier.size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(acrylic.accentColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.Widgets,
                          contentDescription = null,
                          tint = acrylic.accentColor,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                      text = group.appLabel,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = acrylic.primaryText,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    Text(
                      text = "${group.widgets.size}",
                      style = MaterialTheme.typography.labelSmall,
                      color = acrylic.accentColor,
                      modifier =
                        Modifier.clip(FluentPillShape)
                          .background(acrylic.accentColor.copy(alpha = 0.14f))
                          .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }

                  // Widgets inside this app group
                  group.widgets.forEach { item ->
                    WidgetPickerCard(
                      item = item,
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectWidget(item)
                      },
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

@Composable
private fun WidgetPickerCard(
  item: WidgetPickerItem,
  onClick: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  FluentGlassSurface(
    shape = RoundedCornerShape(18.dp),
    alphaOverride = 0.50f,
    onClick = onClick,
    modifier =
      Modifier.fillMaxWidth()
        .testTag("widget_picker_item_${item.packageName}_${item.className.substringAfterLast('.')}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.widgetTitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = acrylic.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${item.spanCols} × ${item.spanRows}  •  ${item.minWidthDp} × ${item.minHeightDp} dp",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = acrylic.secondaryText,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.clip(FluentPillShape)
              .background(acrylic.accentColor.copy(alpha = 0.16f))
              .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AddCircleOutline,
            contentDescription = "Add ${item.widgetTitle} widget",
            tint = acrylic.accentColor,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Add",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = acrylic.accentColor,
          )
        }
      }

      // Preview Image Frame
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.12f))
            .padding(8.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (item.previewBitmap != null) {
          Image(
            bitmap = item.previewBitmap,
            contentDescription = "${item.widgetTitle} preview",
            contentScale = if (item.isIconFallback) ContentScale.Fit else ContentScale.Fit,
            modifier =
              if (item.isIconFallback) Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
              else Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Widgets,
            contentDescription = null,
            tint = acrylic.secondaryText.copy(alpha = 0.55f),
            modifier = Modifier.size(36.dp),
          )
        }
      }
    }
  }
}
