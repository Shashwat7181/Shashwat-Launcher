package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AppInfo
import com.example.ui.theme.FluentTheme
import kotlinx.coroutines.launch

/**
 * 4-digit PIN pad dialog protecting Shashwat Launcher's Hidden Apps Vault.
 * Allows first-time PIN setup, PIN verification, launching hidden apps,
 * restoring apps to the drawer, and resetting the vault PIN.
 */
@Composable
fun HiddenAppsVaultDialog(
  hasVaultPin: Boolean,
  hiddenApps: List<AppInfo>,
  iconShape: IconShapeOption,
  onSetPin: suspend (String) -> Boolean,
  onVerifyPin: suspend (String) -> Boolean,
  onResetPin: () -> Unit,
  onLaunchApp: (AppInfo) -> Unit,
  onUnhideApp: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  val scope = rememberCoroutineScope()

  var isUnlocked by remember { mutableStateOf(false) }
  var enteredPin by remember { mutableStateOf("") }
  var pendingFirstPin by remember { mutableStateOf<String?>(null) }
  var errorText by remember { mutableStateOf<String?>(null) }

  Dialog(onDismissRequest = onDismiss) {
    FluentGlassSurface(
      modifier = Modifier.fillMaxWidth().testTag("hidden_vault_dialog"),
      shape = RoundedCornerShape(28.dp),
      elevated = true,
      alphaOverride = if (acrylic.isLight) 0.94f else 0.90f,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (isUnlocked) Icons.Rounded.Visibility else Icons.Rounded.Lock,
              contentDescription = null,
              tint = acrylic.accentColor,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text =
                when {
                  isUnlocked -> "Hidden Apps"
                  !hasVaultPin && pendingFirstPin == null -> "Create Vault PIN"
                  !hasVaultPin && pendingFirstPin != null -> "Confirm Vault PIN"
                  else -> "Hidden Vault"
                },
              style = MaterialTheme.typography.titleMedium,
              color = acrylic.primaryText,
              fontWeight = FontWeight.SemiBold,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("vault_close_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Close vault",
              tint = acrylic.secondaryText,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isUnlocked) {
          if (hiddenApps.isEmpty()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Rounded.VisibilityOff,
                contentDescription = null,
                tint = acrylic.secondaryText.copy(alpha = 0.6f),
                modifier = Modifier.size(40.dp),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "No hidden apps yet",
                style = MaterialTheme.typography.bodyLarge,
                color = acrylic.primaryText,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Long-press any app in the drawer and choose Hide App.",
                style = MaterialTheme.typography.bodyMedium,
                color = acrylic.secondaryText,
                textAlign = TextAlign.Center,
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(hiddenApps, key = { it.uniqueKey }) { app ->
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(16.dp))
                      .background(acrylic.primaryText.copy(alpha = 0.06f))
                      .clickable {
                        onLaunchApp(app)
                        onDismiss()
                      }
                      .padding(horizontal = 12.dp, vertical = 8.dp),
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
                      onLaunchApp(app)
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
                  TextButton(
                    onClick = { onUnhideApp(app.packageName) },
                    modifier = Modifier.sizeIn(minHeight = 48.dp),
                  ) {
                    Text(
                      text = "Unhide",
                      color = acrylic.accentColor,
                      style = MaterialTheme.typography.labelLarge,
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          TextButton(
            onClick = {
              onResetPin()
              pendingFirstPin = null
              enteredPin = ""
              errorText = null
              isUnlocked = false
            },
            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("vault_reset_pin_button"),
          ) {
            Text(
              text = "Reset PIN",
              color = acrylic.secondaryText,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        } else {
          Text(
            text =
              when {
                errorText != null -> errorText!!
                !hasVaultPin && pendingFirstPin == null -> "Choose a 4-digit PIN to protect hidden apps"
                !hasVaultPin && pendingFirstPin != null -> "Re-enter your 4-digit PIN to confirm"
                else -> "Enter your 4-digit PIN to unlock"
              },
            style = MaterialTheme.typography.bodyMedium,
            color = if (errorText != null) Color(0xFFFF6B6B) else acrylic.secondaryText,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(18.dp))

          // 4 PIN dot indicators
          Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { idx ->
              val filled = idx < enteredPin.length
              Box(
                modifier =
                  Modifier.size(14.dp)
                    .clip(CircleShape)
                    .background(
                      if (filled) acrylic.accentColor else acrylic.primaryText.copy(alpha = 0.22f)
                    ),
              )
            }
          }

          Spacer(modifier = Modifier.height(22.dp))

          val submitDigit: (String) -> Unit = { digit ->
            if (enteredPin.length < 4) {
              errorText = null
              val updated = enteredPin + digit
              enteredPin = updated
              if (updated.length == 4) {
                scope.launch {
                  if (!hasVaultPin) {
                    val first = pendingFirstPin
                    if (first == null) {
                      pendingFirstPin = updated
                      enteredPin = ""
                    } else if (first == updated) {
                      val saved = onSetPin(updated)
                      if (saved) {
                        isUnlocked = true
                        enteredPin = ""
                        pendingFirstPin = null
                      } else {
                        errorText = "Unable to save PIN. Try again."
                        enteredPin = ""
                        pendingFirstPin = null
                      }
                    } else {
                      errorText = "PINs did not match. Try again."
                      enteredPin = ""
                      pendingFirstPin = null
                    }
                  } else {
                    val ok = onVerifyPin(updated)
                    if (ok) {
                      isUnlocked = true
                      enteredPin = ""
                    } else {
                      errorText = "Incorrect PIN. Try again."
                      enteredPin = ""
                    }
                  }
                }
              }
            }
          }

          val rows =
            listOf(
              listOf("1", "2", "3"),
              listOf("4", "5", "6"),
              listOf("7", "8", "9"),
            )

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
              Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                row.forEach { digit ->
                  PinKeyButton(
                    label = digit,
                    onClick = { submitDigit(digit) },
                  )
                }
              }
            }
            Row(
              horizontalArrangement = Arrangement.spacedBy(18.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(60.dp)
                    .clip(CircleShape)
                    .clickable {
                      enteredPin = ""
                      errorText = null
                    },
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Clear",
                  style = MaterialTheme.typography.labelLarge,
                  color = acrylic.secondaryText,
                )
              }
              PinKeyButton(label = "0", onClick = { submitDigit("0") })
              Box(
                modifier =
                  Modifier.size(60.dp)
                    .clip(CircleShape)
                    .clickable {
                      if (enteredPin.isNotEmpty()) {
                        enteredPin = enteredPin.dropLast(1)
                      }
                    }
                    .testTag("vault_backspace_button"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Backspace,
                  contentDescription = "Backspace",
                  tint = acrylic.primaryText,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PinKeyButton(
  label: String,
  onClick: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  Box(
    modifier =
      Modifier.size(60.dp)
        .clip(CircleShape)
        .background(acrylic.primaryText.copy(alpha = 0.09f))
        .clickable(onClick = onClick)
        .testTag("vault_key_$label"),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleLarge,
      color = acrylic.primaryText,
      fontWeight = FontWeight.Medium,
    )
  }
}
