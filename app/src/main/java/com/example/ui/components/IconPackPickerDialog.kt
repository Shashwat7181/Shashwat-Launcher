package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.FluentTheme
import com.example.util.InstalledIconPack

/**
 * Fluent Acrylic modal picker allowing users to switch between built-in One UI 7
 * icons and any installed third-party icon packs (One UI, OxygenOS, Pixel, ADW/Nova).
 */
@Composable
fun IconPackPickerDialog(
  installedPacks: List<InstalledIconPack>,
  selectedPackPackage: String?,
  isLoading: Boolean,
  onSelectPack: (String?) -> Unit,
  onRefresh: () -> Unit,
  onDismiss: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  val isDefaultSelected = selectedPackPackage.isNullOrBlank()

  Dialog(onDismissRequest = onDismiss) {
    FluentGlassSurface(
      shape = RoundedCornerShape(26.dp),
      elevated = true,
      alphaOverride = if (acrylic.isLight) 0.96f else 0.92f,
      modifier = Modifier.fillMaxWidth().testTag("icon_pack_picker_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Icon Pack",
              style = MaterialTheme.typography.titleMedium,
              color = acrylic.primaryText,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Super-squircle masking stays active",
              style = MaterialTheme.typography.labelSmall,
              color = acrylic.secondaryText,
            )
          }
          IconButton(
            onClick = onRefresh,
            enabled = !isLoading,
            modifier = Modifier.testTag("icon_pack_refresh_button"),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = acrylic.accentColor,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh installed icon packs",
                tint = acrylic.accentColor,
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("icon_pack_close_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Close icon pack picker",
              tint = acrylic.secondaryText,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = acrylic.divider)
        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item(key = "builtin_one_ui") {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .sizeIn(minHeight = 56.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(
                    if (isDefaultSelected) acrylic.accentColor.copy(alpha = 0.16f)
                    else acrylic.primaryText.copy(alpha = 0.05f)
                  )
                  .border(
                    width = if (isDefaultSelected) 1.25.dp else 0.75.dp,
                    color =
                      if (isDefaultSelected) acrylic.accentColor.copy(alpha = 0.70f)
                      else acrylic.divider,
                    shape = RoundedCornerShape(16.dp),
                  )
                  .clickable {
                    onSelectPack(null)
                    onDismiss()
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("icon_pack_option_default"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier.size(44.dp).clip(SquircleShape),
                contentAlignment = Alignment.Center,
              ) {
                OneUiSystemIconTile(
                  type = OneUiSystemIconType.SETTINGS,
                  tilePadding = 9.dp,
                  shape = SquircleShape,
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "One UI 7 (Built-in Default)",
                  style = MaterialTheme.typography.bodyLarge,
                  color = acrylic.primaryText,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Original system icons & One UI line glyphs",
                  style = MaterialTheme.typography.labelSmall,
                  color = acrylic.secondaryText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (isDefaultSelected) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Selected",
                  tint = acrylic.accentColor,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }

          items(installedPacks, key = { it.packageName }) { pack ->
            val selected = selectedPackPackage == pack.packageName
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .sizeIn(minHeight = 56.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(
                    if (selected) acrylic.accentColor.copy(alpha = 0.16f)
                    else acrylic.primaryText.copy(alpha = 0.05f)
                  )
                  .border(
                    width = if (selected) 1.25.dp else 0.75.dp,
                    color =
                      if (selected) acrylic.accentColor.copy(alpha = 0.70f)
                      else acrylic.divider,
                    shape = RoundedCornerShape(16.dp),
                  )
                  .clickable {
                    onSelectPack(pack.packageName)
                    onDismiss()
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("icon_pack_option_${pack.packageName}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(44.dp)
                    .clip(SquircleShape)
                    .background(Color.White.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
              ) {
                if (pack.icon != null) {
                  Image(
                    bitmap = pack.icon,
                    contentDescription = pack.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = acrylic.accentColor,
                    modifier = Modifier.size(24.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = pack.label,
                  style = MaterialTheme.typography.bodyLarge,
                  color = acrylic.primaryText,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = pack.packageName,
                  style = MaterialTheme.typography.labelSmall,
                  color = acrylic.secondaryText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Selected",
                  tint = acrylic.accentColor,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }

          if (installedPacks.isEmpty() && !isLoading) {
            item(key = "empty_packs_hint") {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(acrylic.primaryText.copy(alpha = 0.05f))
                    .padding(14.dp),
              ) {
                Text(
                  text =
                    "No third-party icon packs detected yet. Install any One UI, OxygenOS, or Pixel icon pack app and tap Refresh to apply it.",
                  style = MaterialTheme.typography.bodySmall,
                  color = acrylic.secondaryText,
                )
              }
            }
          }
        }
      }
    }
  }
}
