package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppInfo
import com.example.data.model.StickyNote
import com.example.data.model.WeatherCityResult
import com.example.ui.components.AppIconView
import com.example.ui.components.FluentGlassSurface
import com.example.ui.components.FluentPillShape
import com.example.ui.components.PomodoroTimerCard
import com.example.ui.components.QuickCalculatorCard
import com.example.ui.components.WeatherCityPickerDialog
import com.example.ui.components.WeatherWidgetCard
import com.example.ui.theme.FluentTheme
import com.example.ui.viewmodel.LauncherUiState
import com.example.util.SystemControls
import com.example.util.rememberSystemMinuteMillis
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val STICKY_NOTE_COLORS =
  listOf(
    0xFFFFF9C4L, // Yellow
    0xFFBBDEFBL, // Blue
    0xFFC8E6C9L, // Mint
    0xFFF8BBD0L, // Pink
  )

/**
 * Left Glance Feed (Page 0) presenting personalized greeting, color-coded Sticky Notes,
 * 2x4 Frequent & Recent Apps grid, live Digital Wellbeing Screen Time, and live
 * RAM / Internal Storage usage cards inside Fluent Acrylic surfaces.
 */
@Composable
fun GlanceFeedPage(
  state: LauncherUiState,
  onLaunchApp: (AppInfo) -> Unit,
  onAddNote: (String, Long) -> Unit,
  onUpdateNote: (StickyNote) -> Unit,
  onDeleteNote: (String) -> Unit,
  onRefreshSystemStats: () -> Unit,
  onOpenWallpaperPicker: () -> Unit,
  onOpenSettings: () -> Unit,
  onRefreshWeather: () -> Unit,
  onSearchWeatherCity: (String) -> Unit,
  onSelectWeatherCity: (WeatherCityResult) -> Unit,
  onApplyWeatherCityName: (String) -> Unit,
  onToggleWeatherOnHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val acrylic = FluentTheme.acrylic
  val prefs = state.preferences

  var showNoteDialog by remember { mutableStateOf(false) }
  var showCityPicker by remember { mutableStateOf(false) }
  var editingNote by remember { mutableStateOf<StickyNote?>(null) }
  var noteTextDraft by remember { mutableStateOf("") }
  var noteColorDraft by remember { mutableLongStateOf(STICKY_NOTE_COLORS.first()) }

  val nowMillis = rememberSystemMinuteMillis()
  val dateText = remember(nowMillis) { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(nowMillis)) }
  val greeting =
    remember(state.customGreeting, nowMillis) {
      if (state.customGreeting.isNotBlank()) {
        state.customGreeting
      } else {
        when (Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)) {
          in 5..11 -> "Good morning"
          in 12..16 -> "Good afternoon"
          in 17..21 -> "Good evening"
          else -> "Welcome back"
        }
      }
    }

  val openNewNoteDialog: () -> Unit = {
    editingNote = null
    noteTextDraft = ""
    noteColorDraft = STICKY_NOTE_COLORS.first()
    showNoteDialog = true
  }

  LazyColumn(
    modifier = modifier.fillMaxSize().statusBarsPadding().testTag("glance_feed_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Glance Header Card
    item(key = "glance_header") {
      FluentGlassSurface(
        modifier = Modifier.fillMaxWidth().testTag("glance_header_card"),
        alphaOverride = prefs.glassOpacity.coerceIn(0.35f, 0.92f),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
          Text(
            text = greeting,
            style = MaterialTheme.typography.headlineMedium,
            color = acrylic.primaryText,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = dateText,
            style = MaterialTheme.typography.bodyLarge,
            color = acrylic.secondaryText,
          )
          Spacer(modifier = Modifier.height(14.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AssistChip(
              onClick = openNewNoteDialog,
              label = { Text("Add Note") },
              leadingIcon = {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              },
              colors =
                AssistChipDefaults.assistChipColors(
                  labelColor = acrylic.primaryText,
                  leadingIconContentColor = acrylic.accentColor,
                ),
              modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("glance_chip_add_note"),
            )
            AssistChip(
              onClick = onOpenWallpaperPicker,
              label = { Text("Wallpaper") },
              leadingIcon = {
                Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
              },
              colors =
                AssistChipDefaults.assistChipColors(
                  labelColor = acrylic.primaryText,
                  leadingIconContentColor = acrylic.accentColor,
                ),
              modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("glance_chip_wallpaper"),
            )
            AssistChip(
              onClick = onOpenSettings,
              label = { Text("Settings") },
              leadingIcon = {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
              },
              colors =
                AssistChipDefaults.assistChipColors(
                  labelColor = acrylic.primaryText,
                  leadingIconContentColor = acrylic.accentColor,
                ),
              modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("glance_chip_settings"),
            )
          }
        }
      }
    }

    // 1b. Live Weather Widget Card
    item(key = "glance_weather") {
      WeatherWidgetCard(
        weatherState = state.weather,
        configuredCity = prefs.weatherCityName,
        isPinnedToHome = prefs.showWeatherOnHome,
        glassOpacity = prefs.glassOpacity,
        onRefresh = onRefreshWeather,
        onOpenCityPicker = { showCityPicker = true },
        onTogglePinToHome = onToggleWeatherOnHome,
      )
    }

    // 2. Sticky Notes Card
    item(key = "sticky_notes") {
      FluentGlassSurface(
        modifier = Modifier.fillMaxWidth().testTag("glance_sticky_notes_card"),
        alphaOverride = prefs.glassOpacity.coerceIn(0.35f, 0.92f),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.NoteAlt,
                contentDescription = null,
                tint = acrylic.accentColor,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Sticky Notes",
                style = MaterialTheme.typography.titleMedium,
                color = acrylic.primaryText,
              )
            }
            IconButton(
              onClick = openNewNoteDialog,
              modifier = Modifier.testTag("sticky_notes_add_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "New sticky note",
                tint = acrylic.accentColor,
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          if (prefs.stickyNotes.isEmpty()) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(acrylic.primaryText.copy(alpha = 0.06f))
                  .clickable(onClick = openNewNoteDialog)
                  .padding(vertical = 18.dp, horizontal = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Tap + to jot down a quick note",
                style = MaterialTheme.typography.bodyMedium,
                color = acrylic.secondaryText,
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              prefs.stickyNotes.forEach { note ->
                val noteColor = Color(note.colorHex)
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(14.dp))
                      .background(noteColor)
                      .clickable {
                        editingNote = note
                        noteTextDraft = note.text
                        noteColorDraft = note.colorHex
                        showNoteDialog = true
                      }
                      .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = note.text,
                    color = Color(0xFF1B1B1B),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(
                    onClick = { onDeleteNote(note.id) },
                    modifier = Modifier.testTag("sticky_note_delete_${note.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = "Delete note",
                      tint = Color(0xFF424242),
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // 3. Frequent & Recent Apps Card (2x4 Grid)
    item(key = "frequent_apps") {
      FluentGlassSurface(
        modifier = Modifier.fillMaxWidth().testTag("glance_frequent_apps_card"),
        alphaOverride = prefs.glassOpacity.coerceIn(0.35f, 0.92f),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Apps,
              contentDescription = null,
              tint = acrylic.accentColor,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Frequent & Recent",
              style = MaterialTheme.typography.titleMedium,
              color = acrylic.primaryText,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          val gridApps = state.frequentApps.take(8)
          if (gridApps.isEmpty()) {
            Text(
              text = "Open apps to populate your quick-access grid.",
              style = MaterialTheme.typography.bodyMedium,
              color = acrylic.secondaryText,
            )
          } else {
            val rows = gridApps.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              rows.forEach { rowApps ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.Start,
                ) {
                  rowApps.forEach { app ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                      AppIconView(
                        label = app.label,
                        packageName = app.packageName,
                        iconBitmap = app.icon,
                        edgeColorArgb = app.edgeColorArgb,
                        isLegacyIcon = app.isLegacyIcon,
                        hasIconPackOverride = app.hasIconPackOverride,
                        iconShape = prefs.iconShape,
                        iconSize = 48.dp,
                        showLabel = true,
                        labelColor = acrylic.primaryText,
                        hasNotificationBadge = false,
                        onClick = { onLaunchApp(app) },
                      )
                    }
                  }
                  repeat((4 - rowApps.size).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }
      }
    }

    // 4. Daily Study / Pomodoro Focus Timer Card
    item(key = "pomodoro_timer") {
      PomodoroTimerCard(glassOpacity = prefs.glassOpacity)
    }

    // 5. Quick Basic / Scientific Calculator Card
    item(key = "quick_calculator") {
      QuickCalculatorCard(glassOpacity = prefs.glassOpacity)
    }

    // 6. Screen Time / Digital Wellbeing Card
    item(key = "screen_time") {
      val summary = state.screenTimeSummary
      FluentGlassSurface(
        modifier = Modifier.fillMaxWidth().testTag("glance_screen_time_card"),
        alphaOverride = prefs.glassOpacity.coerceIn(0.35f, 0.92f),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.HourglassTop,
                contentDescription = null,
                tint = acrylic.accentColor,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Screen Time",
                style = MaterialTheme.typography.titleMedium,
                color = acrylic.primaryText,
              )
            }
            if (summary.hasPermission) {
              Text(
                text = SystemControls.formatDuration(summary.totalMillis),
                style = MaterialTheme.typography.titleSmall,
                color = acrylic.accentColor,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          if (!summary.hasPermission) {
            Text(
              text = "Grant Usage Access to see today's screen time and top apps.",
              style = MaterialTheme.typography.bodyMedium,
              color = acrylic.secondaryText,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
              onClick = { SystemControls.openUsageAccessSettings(context) },
              colors = ButtonDefaults.buttonColors(containerColor = acrylic.accentColor),
              shape = FluentPillShape,
              modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("grant_usage_access_button"),
            ) {
              Text("Grant Usage Access")
            }
          } else if (summary.topApps.isEmpty()) {
            Text(
              text = "No usage recorded yet today.",
              style = MaterialTheme.typography.bodyMedium,
              color = acrylic.secondaryText,
            )
          } else {
            val maxAppDuration = summary.topApps.maxOf { it.durationMillis }.coerceAtLeast(1L)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              summary.topApps.forEach { entry ->
                Column(modifier = Modifier.fillMaxWidth()) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = entry.label,
                      style = MaterialTheme.typography.bodyMedium,
                      color = acrylic.primaryText,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = SystemControls.formatDuration(entry.durationMillis),
                      style = MaterialTheme.typography.bodyMedium,
                      color = acrylic.secondaryText,
                    )
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  LinearProgressIndicator(
                    progress = { (entry.durationMillis.toFloat() / maxAppDuration.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(FluentPillShape),
                    color = acrylic.accentColor,
                    trackColor = acrylic.primaryText.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 5. Device Memory & Storage Card
    item(key = "device_resources") {
      val stats = state.deviceStats
      FluentGlassSurface(
        modifier = Modifier.fillMaxWidth().testTag("glance_device_stats_card"),
        alphaOverride = prefs.glassOpacity.coerceIn(0.35f, 0.92f),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Memory,
                contentDescription = null,
                tint = acrylic.accentColor,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Memory & Storage",
                style = MaterialTheme.typography.titleMedium,
                color = acrylic.primaryText,
              )
            }
            IconButton(
              onClick = onRefreshSystemStats,
              modifier = Modifier.testTag("device_stats_refresh_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh device stats",
                tint = acrylic.secondaryText,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          ResourceProgressRow(
            title = "RAM",
            detail = "${SystemControls.formatGigabytes(stats.ramUsedBytes)} / ${SystemControls.formatGigabytes(stats.ramTotalBytes)}",
            progress = stats.ramUsedFraction,
          )

          Spacer(modifier = Modifier.height(12.dp))

          ResourceProgressRow(
            title = "Internal Storage",
            detail = "${SystemControls.formatGigabytes(stats.storageUsedBytes)} / ${SystemControls.formatGigabytes(stats.storageTotalBytes)}",
            progress = stats.storageUsedFraction,
          )
        }
      }
    }

    item(key = "bottom_spacer") {
      Spacer(modifier = Modifier.navigationBarsPadding().height(12.dp))
    }
  }

  if (showNoteDialog) {
    AlertDialog(
      onDismissRequest = { showNoteDialog = false },
      title = { Text(if (editingNote == null) "New Sticky Note" else "Edit Sticky Note") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          OutlinedTextField(
            value = noteTextDraft,
            onValueChange = { noteTextDraft = it },
            label = { Text("Note") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("sticky_note_input"),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            STICKY_NOTE_COLORS.forEach { hex ->
              val selected = noteColorDraft == hex
              Box(
                modifier =
                  Modifier.size(48.dp)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .then(
                      if (selected) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                      } else {
                        Modifier.border(1.dp, Color.Black.copy(alpha = 0.16f), CircleShape)
                      }
                    )
                    .clickable { noteColorDraft = hex },
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val trimmed = noteTextDraft.trim()
            if (trimmed.isNotEmpty()) {
              val existing = editingNote
              if (existing == null) {
                onAddNote(trimmed, noteColorDraft)
              } else {
                onUpdateNote(existing.copy(text = trimmed, colorHex = noteColorDraft))
              }
            }
            showNoteDialog = false
          },
          modifier = Modifier.testTag("sticky_note_save_button"),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") }
      },
    )
  }

  if (showCityPicker) {
    WeatherCityPickerDialog(
      weatherState = state.weather,
      currentCity = prefs.weatherCityName,
      onSearchCity = onSearchWeatherCity,
      onSelectCity = onSelectWeatherCity,
      onApplyCityName = onApplyWeatherCityName,
      onDismiss = { showCityPicker = false },
    )
  }
}

@Composable
private fun ResourceProgressRow(
  title: String,
  detail: String,
  progress: Float,
) {
  val acrylic = FluentTheme.acrylic
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        color = acrylic.primaryText,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = detail,
        style = MaterialTheme.typography.bodyMedium,
        color = acrylic.secondaryText,
        fontSize = 12.sp,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    LinearProgressIndicator(
      progress = { progress.coerceIn(0f, 1f) },
      modifier = Modifier.fillMaxWidth().height(7.dp).clip(FluentPillShape),
      color = acrylic.accentColor,
      trackColor = acrylic.primaryText.copy(alpha = 0.14f),
      strokeCap = StrokeCap.Round,
    )
  }
}
