package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AppInfo
import com.example.ui.components.AppIconView
import com.example.ui.components.FluentGlassSurface
import com.example.ui.components.FluentPillShape
import com.example.ui.components.IconShapeOption
import com.example.ui.theme.FluentTheme

@Composable
fun SettingsCategoryRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  badgeText: String? = null,
  testTag: String,
  onClick: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .sizeIn(minHeight = 64.dp)
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 12.dp)
        .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.size(42.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(acrylic.accentColor.copy(alpha = 0.16f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = acrylic.accentColor,
        modifier = Modifier.size(22.dp),
      )
    }
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = acrylic.primaryText,
        fontWeight = FontWeight.SemiBold,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = acrylic.secondaryText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (badgeText != null) {
      Spacer(modifier = Modifier.width(8.dp))
      Box(
        modifier =
          Modifier.clip(FluentPillShape)
            .background(acrylic.accentColor.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
      ) {
        Text(
          text = badgeText,
          style = MaterialTheme.typography.labelSmall,
          color = acrylic.accentColor,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
    Spacer(modifier = Modifier.width(4.dp))
    Icon(
      imageVector = Icons.Rounded.ChevronRight,
      contentDescription = null,
      tint = acrylic.secondaryText,
    )
  }
}

@Composable
fun SettingsToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .sizeIn(minHeight = 60.dp)
        .clickable { onCheckedChange(!checked) }
        .padding(horizontal = 16.dp, vertical = 10.dp)
        .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = acrylic.primaryText,
        fontWeight = FontWeight.Medium,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = acrylic.secondaryText,
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = acrylic.accentColor,
        ),
    )
  }
}

@Composable
fun SettingsSliderRow(
  title: String,
  valueLabel: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  testTag: String,
  onValueChange: (Float) -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = acrylic.primaryText,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = valueLabel,
        style = MaterialTheme.typography.labelLarge,
        color = acrylic.accentColor,
        fontWeight = FontWeight.SemiBold,
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Slider(
      value = value.coerceIn(valueRange.start, valueRange.endInclusive),
      onValueChange = onValueChange,
      valueRange = valueRange,
      colors =
        SliderDefaults.colors(
          thumbColor = acrylic.accentColor,
          activeTrackColor = acrylic.accentColor,
          inactiveTrackColor = acrylic.primaryText.copy(alpha = 0.2f),
        ),
      modifier = Modifier.fillMaxWidth().testTag(testTag),
    )
  }
}

@Composable
fun <T> SettingsSegmentedSelector(
  options: List<Pair<T, String>>,
  selected: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
) {
  val acrylic = FluentTheme.acrylic
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(FluentPillShape)
        .background(acrylic.primaryText.copy(alpha = 0.08f))
        .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    options.forEach { (value, label) ->
      val isSelected = value == selected
      Box(
        modifier =
          Modifier.weight(1f)
            .sizeIn(minHeight = 44.dp)
            .clip(FluentPillShape)
            .background(if (isSelected) acrylic.accentColor else Color.Transparent)
            .clickable { onSelect(value) }
            .padding(horizontal = 6.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = if (isSelected) Color.White else acrylic.primaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun DockAppPickerDialog(
  slotLabel: String,
  allApps: List<AppInfo>,
  iconShape: IconShapeOption,
  onSelectApp: (AppInfo) -> Unit,
  onDismiss: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  Dialog(onDismissRequest = onDismiss) {
    FluentGlassSurface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      elevated = true,
      alphaOverride = if (acrylic.isLight) 0.96f else 0.92f,
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Choose app for $slotLabel",
            style = MaterialTheme.typography.titleMedium,
            color = acrylic.primaryText,
            fontWeight = FontWeight.SemiBold,
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = acrylic.secondaryText)
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(allApps, key = { it.uniqueKey }) { app ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    onSelectApp(app)
                    onDismiss()
                  }
                  .padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AppIconView(
                label = app.label,
                packageName = app.packageName,
                iconBitmap = app.icon,
                edgeColorArgb = app.edgeColorArgb,
                isLegacyIcon = app.isLegacyIcon,
                hasIconPackOverride = app.hasIconPackOverride,
                iconShape = iconShape,
                iconSize = 44.dp,
                showLabel = false,
                onClick = {
                  onSelectApp(app)
                  onDismiss()
                },
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = acrylic.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AccentColorSwatchRow(
  colors: List<Pair<Int, Color>>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  checkIcon: ImageVector,
) {
  val acrylic = FluentTheme.acrylic
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    colors.forEach { (index, color) ->
      val isSelected = index == selectedIndex
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(CircleShape)
            .border(
              width = if (isSelected) 2.5.dp else 1.dp,
              color = if (isSelected) acrylic.primaryText else acrylic.hairlineBorder,
              shape = CircleShape,
            )
            .clickable { onSelect(index) }
            .padding(5.dp)
            .testTag("accent_swatch_$index"),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier.size(34.dp).clip(CircleShape).background(color),
          contentAlignment = Alignment.Center,
        ) {
          if (isSelected) {
            Icon(
              imageVector = checkIcon,
              contentDescription = "Selected accent color",
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}
