package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.UploadFile
import com.example.data.model.HomeClockStyle
import com.example.ui.components.AppIconView
import com.example.ui.components.CustomizationBarEditorDialog
import com.example.ui.components.DefaultWallpaperCanvas
import com.example.ui.components.FluentGlassSurface
import com.example.ui.components.FluentPillShape
import com.example.ui.components.IconPackPickerDialog
import com.example.ui.components.IconShapeOption
import com.example.ui.components.fluentIcon
import com.example.ui.theme.FluentAccentColor
import com.example.ui.theme.FluentAzure
import com.example.ui.theme.FluentTheme
import com.example.ui.theme.LauncherThemeMode
import com.example.ui.viewmodel.LauncherUiState
import com.example.ui.viewmodel.LauncherViewModel
import com.example.ui.viewmodel.SettingsSection
import java.io.File
import kotlin.math.roundToInt

/**
 * Full Microsoft Launcher Settings experience styled in Fluent Acrylic with smooth
 * category navigation covering Wallpaper, Theme & Appearance, Home Screen Layout,
 * Dock customization (10 slots), App Drawer, Gestures, and Default Home role setup.
 */
@Composable
fun LauncherSettingsScreen(
  state: LauncherUiState,
  viewModel: LauncherViewModel,
  onPickWallpaper: () -> Unit,
  onCustomizeCurrentWallpaper: () -> Unit = {},
  onExportBackup: () -> Unit,
  onImportBackup: () -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val acrylic = FluentTheme.acrylic
  val prefs = state.preferences

  var editingDockSlotIndex by remember { mutableIntStateOf(-1) }
  var showDockAppPicker by remember { mutableStateOf(false) }
  var showCustomizationBarEditor by remember { mutableStateOf(false) }
  var editingCustomizationSlot by remember { mutableStateOf<Int?>(null) }
  var showIconPackPicker by remember { mutableStateOf(false) }
  val activePackLabel =
    remember(prefs.selectedIconPackPackage, state.installedIconPacks) {
      val selectedPkg = prefs.selectedIconPackPackage
      if (selectedPkg.isNullOrBlank()) {
        "One UI 7 (Built-in)"
      } else {
        state.installedIconPacks.firstOrNull { it.packageName == selectedPkg }?.label ?: selectedPkg
      }
    }

  Box(modifier = modifier.fillMaxSize().statusBarsPadding()) {
    FluentGlassSurface(
      modifier = Modifier.fillMaxSize().testTag("launcher_settings_screen"),
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
      elevated = true,
      alphaOverride = if (acrylic.isLight) 0.96f else 0.92f,
    ) {
      Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        // Header Bar
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("settings_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back",
              tint = acrylic.primaryText,
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = state.settingsSection.title,
              style = MaterialTheme.typography.titleLarge,
              color = acrylic.primaryText,
              fontWeight = FontWeight.SemiBold,
            )
            if (state.settingsSection == SettingsSection.OVERVIEW) {
              Text(
                text = "Shashwat Launcher",
                style = MaterialTheme.typography.bodyMedium,
                color = acrylic.secondaryText,
              )
            }
          }
        }

        HorizontalDivider(color = acrylic.divider)

        AnimatedContent(
          targetState = state.settingsSection,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "settings_section_transition",
          modifier = Modifier.weight(1f),
        ) { section ->
          when (section) {
            SettingsSection.OVERVIEW ->
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                // Prominent Default Launcher Banner Button
                item(key = "default_launcher_card") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    alphaOverride = if (acrylic.isLight) 0.85f else 0.55f,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector =
                            if (state.isDefaultLauncher) Icons.Rounded.CheckCircle
                            else Icons.Rounded.Home,
                          contentDescription = null,
                          tint = if (state.isDefaultLauncher) Color(0xFF4CAF50) else FluentAzure,
                          modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text =
                              if (state.isDefaultLauncher) "Default Home App Active"
                              else "Set as Default Launcher",
                            style = MaterialTheme.typography.titleSmall,
                            color = acrylic.primaryText,
                            fontWeight = FontWeight.SemiBold,
                          )
                          Text(
                            text =
                              if (state.isDefaultLauncher) "Shashwat Launcher opens on Home press."
                              else "Make Shashwat Launcher your system home screen.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = acrylic.secondaryText,
                          )
                        }
                      }
                      Spacer(modifier = Modifier.height(12.dp))
                      Button(
                        onClick = onRequestDefaultLauncher,
                        colors = ButtonDefaults.buttonColors(containerColor = FluentAzure),
                        shape = FluentPillShape,
                        modifier =
                          Modifier.fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag("set_default_launcher_button"),
                      ) {
                        Text(
                          text =
                            if (state.isDefaultLauncher) "Manage Default Home"
                            else "Set as Default Launcher",
                          color = Color.White,
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                    }
                  }
                }

                item(key = "categories_card") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                      SettingsCategoryRow(
                        icon = Icons.Rounded.Wallpaper,
                        title = "Wallpaper",
                        subtitle =
                          if (state.wallpaper.hasCustomWallpaper) {
                            state.wallpaper.attribution ?: "Custom root-layer photo active"
                          } else {
                            "Default midnight-to-azure backdrop"
                          },
                        testTag = "settings_cat_wallpaper",
                        onClick = { viewModel.selectSettingsSection(SettingsSection.WALLPAPER) },
                      )
                      HorizontalDivider(color = acrylic.divider, modifier = Modifier.padding(horizontal = 16.dp))
                      SettingsCategoryRow(
                        icon = Icons.Rounded.Palette,
                        title = "Theme & Appearance",
                        subtitle =
                          if (prefs.autoWallpaperTint) "${prefs.themeMode.displayName} • Auto Wallpaper Tint"
                          else "${prefs.themeMode.displayName} • ${prefs.accentColor.displayName}",
                        testTag = "settings_cat_theme",
                        onClick = { viewModel.selectSettingsSection(SettingsSection.THEME) },
                      )
                      HorizontalDivider(color = acrylic.divider, modifier = Modifier.padding(horizontal = 16.dp))
                      SettingsCategoryRow(
                        icon = Icons.Rounded.GridView,
                        title = "Home Screen Layout",
                        subtitle = "${prefs.gridColumns}×${prefs.gridRows} grid • ${prefs.iconShape.displayName} icons",
                        testTag = "settings_cat_home",
                        onClick = { viewModel.selectSettingsSection(SettingsSection.HOME_LAYOUT) },
                      )
                      HorizontalDivider(color = acrylic.divider, modifier = Modifier.padding(horizontal = 16.dp))
                      SettingsCategoryRow(
                        icon = Icons.Rounded.Dock,
                        title = "Dock Settings",
                        subtitle =
                          if (prefs.enableExpandableDock) "Expandable 2nd row & quick toggles enabled"
                          else "Compact 5-icon dock",
                        testTag = "settings_cat_dock",
                        onClick = { viewModel.selectSettingsSection(SettingsSection.DOCK) },
                      )
                      HorizontalDivider(color = acrylic.divider, modifier = Modifier.padding(horizontal = 16.dp))
                      SettingsCategoryRow(
                        icon = Icons.Rounded.Apps,
                        title = "App Drawer",
                        subtitle = "${prefs.drawerColumns} columns • ${prefs.hiddenApps.size} hidden",
                        testTag = "settings_cat_drawer",
                        onClick = { viewModel.selectSettingsSection(SettingsSection.APP_DRAWER) },
                      )
                      HorizontalDivider(color = acrylic.divider, modifier = Modifier.padding(horizontal = 16.dp))
                      SettingsCategoryRow(
                        icon = Icons.Rounded.TouchApp,
                        title = "Gestures",
                        subtitle =
                          if (prefs.doubleTapToLock) "Double-tap AOD sleep mode active"
                          else "Configure sleep clock & shade gestures",
                        badgeText = if (prefs.doubleTapToLock) "Active" else null,
                        testTag = "settings_cat_gestures",
                        onClick = { viewModel.selectSettingsSection(SettingsSection.GESTURES) },
                      )
                    }
                  }
                }

                // Backup & Restore Layout Card (Zero-Permission SAF JSON)
                item(key = "backup_restore_card") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                      Text(
                        text = "Backup & Restore Layout",
                        style = MaterialTheme.typography.titleSmall,
                        color = acrylic.primaryText,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = "Save or restore dock apps, folders, sticky notes, shortcuts, and theme settings as a JSON file.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = acrylic.secondaryText,
                      )
                      Spacer(modifier = Modifier.height(12.dp))
                      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                          onClick = onExportBackup,
                          colors = ButtonDefaults.buttonColors(containerColor = acrylic.accentColor),
                          shape = FluentPillShape,
                          modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("settings_export_backup"),
                        ) {
                          Icon(Icons.Rounded.SaveAlt, null, modifier = Modifier.size(18.dp))
                          Spacer(modifier = Modifier.width(6.dp))
                          Text("Export")
                        }
                        OutlinedButton(
                          onClick = onImportBackup,
                          shape = FluentPillShape,
                          modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("settings_import_backup"),
                        ) {
                          Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                          Spacer(modifier = Modifier.width(6.dp))
                          Text("Restore")
                        }
                      }
                    }
                  }
                }

                // About & Developer Card
                item(key = "about_developer_card") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                    modifier = Modifier.fillMaxWidth().testTag("settings_about_developer_card"),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(18.dp),
                      verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                      ) {
                        Box(
                          modifier =
                            Modifier.size(48.dp)
                              .clip(CircleShape)
                              .background(acrylic.accentColor.copy(alpha = 0.20f)),
                          contentAlignment = Alignment.Center,
                        ) {
                          Text(
                            text = "SM",
                            style = MaterialTheme.typography.titleMedium,
                            color = acrylic.accentColor,
                            fontWeight = FontWeight.Bold,
                          )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = "Shashwat Launcher",
                            style = MaterialTheme.typography.titleSmall,
                            color = acrylic.primaryText,
                            fontWeight = FontWeight.SemiBold,
                          )
                          Text(
                            text = "Version ${com.example.BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = acrylic.secondaryText,
                          )
                        }
                      }
                      HorizontalDivider(color = acrylic.divider)
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = "Developer",
                          style = MaterialTheme.typography.bodyMedium,
                          color = acrylic.secondaryText,
                        )
                        Text(
                          text = "Shashwat Mishra",
                          style = MaterialTheme.typography.bodyMedium,
                          color = acrylic.primaryText,
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = "Designed & Built by",
                          style = MaterialTheme.typography.bodyMedium,
                          color = acrylic.secondaryText,
                        )
                        Text(
                          text = "Shashwat Mishra",
                          style = MaterialTheme.typography.bodyMedium,
                          color = acrylic.primaryText,
                          fontWeight = FontWeight.Medium,
                        )
                      }
                      Text(
                        text = "© 2026 Shashwat Mishra • All rights reserved",
                        style = MaterialTheme.typography.labelSmall,
                        color = acrylic.secondaryText.copy(alpha = 0.80f),
                      )
                    }
                  }
                }
              }

            SettingsSection.WALLPAPER ->
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                item(key = "wallpaper_preview") {
                  val file =
                    remember(state.wallpaper.filePath, state.wallpaper.versionTimestamp) {
                      state.wallpaper.filePath?.let { File(it) }?.takeIf { it.exists() }
                    }

                  Box(
                    modifier =
                      Modifier.fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(22.dp)),
                  ) {
                    DefaultWallpaperCanvas(scrimAlpha = state.wallpaper.dimOpacity)
                    if (file != null) {
                      AsyncImage(
                        model =
                          ImageRequest.Builder(context)
                            .data(file)
                            .bitmapConfig(android.graphics.Bitmap.Config.ARGB_8888)
                            .size(coil.size.Size.ORIGINAL)
                            .memoryCacheKey("preview_wp_${state.wallpaper.versionTimestamp}")
                            .build(),
                        contentDescription = "Wallpaper preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                      Box(
                        modifier =
                          Modifier.fillMaxSize()
                            .background(Color.Black.copy(alpha = state.wallpaper.dimOpacity)),
                      )
                    }
                    Text(
                      text =
                        state.wallpaper.attribution
                          ?: if (file != null) "Custom Gallery Wallpaper"
                          else "Default Fluent Backdrop",
                      color = Color.White,
                      style = MaterialTheme.typography.labelLarge,
                      modifier =
                        Modifier.align(Alignment.BottomStart)
                          .padding(14.dp)
                          .clip(FluentPillShape)
                          .background(Color.Black.copy(alpha = 0.45f))
                          .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                  }
                }

                item(key = "wallpaper_actions") {
                  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                      onClick = onPickWallpaper,
                      colors = ButtonDefaults.buttonColors(containerColor = acrylic.accentColor),
                      shape = FluentPillShape,
                      modifier =
                        Modifier.fillMaxWidth()
                          .sizeIn(minHeight = 50.dp)
                          .testTag("wallpaper_choose_gallery_button"),
                    ) {
                      Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(20.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text("Choose from Gallery")
                    }

                    OutlinedButton(
                      onClick = { viewModel.fetchDailyBingWallpaper() },
                      enabled = !state.wallpaper.isLoading,
                      shape = FluentPillShape,
                      modifier =
                        Modifier.fillMaxWidth()
                          .sizeIn(minHeight = 50.dp)
                          .testTag("wallpaper_bing_hd_button"),
                    ) {
                      if (state.wallpaper.isLoading) {
                        CircularProgressIndicator(
                          modifier = Modifier.size(18.dp),
                          strokeWidth = 2.dp,
                          color = acrylic.accentColor,
                        )
                      } else {
                        Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(20.dp))
                      }
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        if (state.wallpaper.isLoading) "Downloading Bing Wallpaper..."
                        else "Apply Today's Bing HD Wallpaper",
                      )
                    }

                    if (state.wallpaper.hasCustomWallpaper) {
                      OutlinedButton(
                        onClick = onCustomizeCurrentWallpaper,
                        shape = FluentPillShape,
                        modifier =
                          Modifier.fillMaxWidth()
                            .sizeIn(minHeight = 50.dp)
                            .testTag("wallpaper_crop_current_button"),
                      ) {
                        Icon(Icons.Rounded.Crop, null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Crop & Customize Current Wallpaper")
                      }

                      TextButton(
                        onClick = { viewModel.clearWallpaper() },
                        modifier =
                          Modifier.align(Alignment.CenterHorizontally)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("wallpaper_reset_button"),
                      ) {
                        Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset to Default Backdrop")
                      }
                    }
                  }
                }

                item(key = "wallpaper_sliders") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                      SettingsSliderRow(
                        title = "Wallpaper Dimness",
                        valueLabel = "${(prefs.wallpaperDimOpacity * 100).roundToInt()}%",
                        value = prefs.wallpaperDimOpacity,
                        valueRange = 0f..0.80f,
                        testTag = "slider_wallpaper_dim",
                        onValueChange = { viewModel.setWallpaperDimOpacity(it) },
                      )
                      HorizontalDivider(color = acrylic.divider, modifier = Modifier.padding(horizontal = 16.dp))
                      SettingsSliderRow(
                        title =
                          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Wallpaper Blur"
                          else "Wallpaper Blur (Android 12+)",
                        valueLabel = "${prefs.wallpaperBlurRadiusDp.roundToInt()} dp",
                        value = prefs.wallpaperBlurRadiusDp,
                        valueRange = 0f..20f,
                        testTag = "slider_wallpaper_blur",
                        onValueChange = { viewModel.setWallpaperBlurRadiusDp(it) },
                      )
                    }
                  }
                }
              }

            SettingsSection.THEME ->
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                item(key = "theme_mode") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                      Text(
                        text = "Fluent Surface Mode",
                        style = MaterialTheme.typography.titleSmall,
                        color = acrylic.primaryText,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Spacer(modifier = Modifier.height(10.dp))
                      SettingsSegmentedSelector(
                        options =
                          listOf(
                            LauncherThemeMode.LIGHT to "Light",
                            LauncherThemeMode.DARK to "Dark",
                            LauncherThemeMode.TRANSPARENT to "Transparent",
                          ),
                        selected = prefs.themeMode,
                        onSelect = { viewModel.setThemeMode(it) },
                        modifier = Modifier.testTag("theme_mode_selector"),
                      )
                    }
                  }
                }

                item(key = "glass_opacity") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    SettingsSliderRow(
                      title = "Glass Opacity",
                      valueLabel = "${(prefs.glassOpacity * 100).roundToInt()}%",
                      value = prefs.glassOpacity,
                      valueRange = 0.30f..0.95f,
                      testTag = "slider_glass_opacity",
                      onValueChange = { viewModel.setGlassOpacity(it) },
                    )
                  }
                }

                item(key = "auto_wallpaper_tint") {
                  val extractedColor =
                    (state.wallpaper.dominantColorArgb ?: prefs.wallpaperDominantColorArgb)?.let {
                      Color(it)
                    }
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                      SettingsToggleRow(
                        title = "Auto Wallpaper Tint",
                        subtitle =
                          if (extractedColor != null) {
                            "Subtly tint glass cards, search rim & scroller from your wallpaper"
                          } else {
                            "Pick a gallery or Bing wallpaper to extract a matching Monet tint"
                          },
                        checked = prefs.autoWallpaperTint,
                        testTag = "toggle_auto_wallpaper_tint",
                        onCheckedChange = { viewModel.setAutoWallpaperTint(it) },
                      )
                      if (extractedColor != null) {
                        Row(
                          modifier =
                            Modifier.fillMaxWidth()
                              .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Box(
                            modifier =
                              Modifier.size(20.dp)
                                .clip(CircleShape)
                                .background(extractedColor)
                                .border(1.dp, acrylic.specularBorderTop, CircleShape),
                          )
                          Spacer(modifier = Modifier.width(8.dp))
                          Text(
                            text = "Extracted dominant wallpaper tone",
                            style = MaterialTheme.typography.labelSmall,
                            color = acrylic.secondaryText,
                          )
                        }
                      }
                    }
                  }
                }

                item(key = "accent_swatches") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp)) {
                      Text(
                        text =
                          if (prefs.autoWallpaperTint) "Fallback Accent — ${prefs.accentColor.displayName}"
                          else "Accent Color — ${prefs.accentColor.displayName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = acrylic.primaryText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp),
                      )
                      AccentColorSwatchRow(
                        colors =
                          FluentAccentColor.entries.mapIndexed { index, accent ->
                            index to accent.primary
                          },
                        selectedIndex = prefs.accentColorIndex,
                        onSelect = { viewModel.setAccentColorIndex(it) },
                        checkIcon = Icons.Rounded.Check,
                      )
                    }
                  }
                }

                item(key = "theme_icon_pack_shortcut") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    SettingsCategoryRow(
                      icon = Icons.Rounded.Apps,
                      title = "Icon Pack",
                      subtitle = "$activePackLabel • One UI, OxygenOS & Pixel packs",
                      testTag = "settings_theme_icon_pack",
                      onClick = {
                        viewModel.refreshInstalledIconPacks()
                        showIconPackPicker = true
                      },
                    )
                  }
                }
              }

            SettingsSection.HOME_LAYOUT ->
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                item(key = "clock_style") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                      Text(
                        text = "Home Clock Style",
                        style = MaterialTheme.typography.titleSmall,
                        color = acrylic.primaryText,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text =
                          when (prefs.homeClockStyle) {
                            HomeClockStyle.CLASSIC_THIN -> "Sleek ultra-light horizontal clock"
                            HomeClockStyle.MODERN_BOLD_STACK -> "Large two-line stacked hours and minutes"
                            HomeClockStyle.MINIMAL_ANALOG_DIGITAL -> "Compact circular Fluent dial beside date & time"
                          },
                        style = MaterialTheme.typography.bodyMedium,
                        color = acrylic.secondaryText,
                      )
                      Spacer(modifier = Modifier.height(10.dp))
                      SettingsSegmentedSelector(
                        options =
                          listOf(
                            HomeClockStyle.CLASSIC_THIN to "Classic",
                            HomeClockStyle.MODERN_BOLD_STACK to "Bold Stack",
                            HomeClockStyle.MINIMAL_ANALOG_DIGITAL to "Analog",
                          ),
                        selected = prefs.homeClockStyle,
                        onSelect = { viewModel.setHomeClockStyle(it) },
                        modifier = Modifier.testTag("home_clock_style_selector"),
                      )
                    }
                  }
                }

                item(key = "grid_size") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                      Text(
                        text = "Grid Size",
                        style = MaterialTheme.typography.titleSmall,
                        color = acrylic.primaryText,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Spacer(modifier = Modifier.height(10.dp))
                      SettingsSegmentedSelector(
                        options =
                          listOf(
                            (4 to 5) to "4 × 5",
                            (5 to 5) to "5 × 5",
                            (5 to 6) to "5 × 6",
                          ),
                        selected = prefs.gridColumns to prefs.gridRows,
                        onSelect = { (cols, rows) ->
                          viewModel.setGridColumns(cols)
                          viewModel.setGridRows(rows)
                        },
                        modifier = Modifier.testTag("home_grid_size_selector"),
                      )
                    }
                  }
                }

                item(key = "icon_shape_and_size") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                      SettingsSliderRow(
                        title = "Icon Size",
                        valueLabel = "${prefs.iconSizeDp} dp",
                        value = prefs.iconSizeDp.toFloat(),
                        valueRange = 44f..64f,
                        testTag = "slider_icon_size",
                        onValueChange = { viewModel.setIconSizeDp(it.roundToInt()) },
                      )
                      HorizontalDivider(color = acrylic.divider, modifier = Modifier.padding(horizontal = 16.dp))
                      Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                          text = "Icon Shape",
                          style = MaterialTheme.typography.titleSmall,
                          color = acrylic.primaryText,
                          fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsSegmentedSelector(
                          options =
                            IconShapeOption.entries.map { it to it.displayName },
                          selected = prefs.iconShape,
                          onSelect = { viewModel.setIconShape(it) },
                          modifier = Modifier.testTag("icon_shape_selector"),
                        )
                      }
                      HorizontalDivider(color = acrylic.divider, modifier = Modifier.padding(horizontal = 16.dp))
                      SettingsCategoryRow(
                        icon = Icons.Rounded.Apps,
                        title = "Third-Party Icon Pack",
                        subtitle =
                          if (prefs.selectedIconPackPackage.isNullOrBlank()) {
                            "$activePackLabel • Tap to apply One UI, OxygenOS or Pixel packs"
                          } else {
                            "Active: $activePackLabel"
                          },
                        badgeText = if (!prefs.selectedIconPackPackage.isNullOrBlank()) "Pack" else null,
                        testTag = "settings_home_icon_pack",
                        onClick = {
                          viewModel.refreshInstalledIconPacks()
                          showIconPackPicker = true
                        },
                      )
                    }
                  }
                }

                item(key = "home_toggles") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                      SettingsToggleRow(
                        title = "Show App Labels",
                        subtitle = "Display app names below icons on Home and Drawer",
                        checked = prefs.showAppLabels,
                        testTag = "toggle_show_labels",
                        onCheckedChange = { viewModel.setShowAppLabels(it) },
                      )
                      HorizontalDivider(color = acrylic.divider, modifier = Modifier.padding(horizontal = 16.dp))
                      SettingsToggleRow(
                        title = "Show Status Bar",
                        subtitle = "Hide for a cleaner, full-bleed home workspace",
                        checked = prefs.showStatusBar,
                        testTag = "toggle_show_status_bar",
                        onCheckedChange = { viewModel.setShowStatusBar(it) },
                      )
                    }
                  }
                }

                item(key = "customization_bar_slots") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = "Quick Customization Bar (5 Buttons)",
                            style = MaterialTheme.typography.titleSmall,
                            color = acrylic.primaryText,
                            fontWeight = FontWeight.SemiBold,
                          )
                          Text(
                            text = "Reorder or replace Home long-press buttons",
                            style = MaterialTheme.typography.labelSmall,
                            color = acrylic.secondaryText,
                          )
                        }
                        TextButton(
                          onClick = { viewModel.resetCustomizationBarActions() },
                          modifier = Modifier.testTag("settings_reset_customization_bar"),
                        ) {
                          Text("Reset", color = acrylic.accentColor)
                        }
                      }

                      prefs.customizationBarActions.forEachIndexed { index, action ->
                        Row(
                          modifier =
                            Modifier.fillMaxWidth()
                              .padding(horizontal = 12.dp, vertical = 2.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Box(
                            modifier =
                              Modifier.size(36.dp)
                                .clip(CircleShape)
                                .background(acrylic.accentColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                          ) {
                            Icon(
                              imageVector = action.fluentIcon(),
                              contentDescription = action.label,
                              tint = acrylic.accentColor,
                              modifier = Modifier.size(18.dp),
                            )
                          }
                          Spacer(modifier = Modifier.width(10.dp))
                          Column(modifier = Modifier.weight(1f)) {
                            Text(
                              text = "${index + 1}. ${action.label}",
                              style = MaterialTheme.typography.bodyMedium,
                              color = acrylic.primaryText,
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
                              onClick = { viewModel.moveCustomizationBarSlot(index, index - 1) },
                            ) {
                              Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = "Move up",
                                tint = acrylic.secondaryText,
                                modifier = Modifier.size(18.dp),
                              )
                            }
                          }
                          if (index < prefs.customizationBarActions.lastIndex) {
                            IconButton(
                              onClick = { viewModel.moveCustomizationBarSlot(index, index + 1) },
                            ) {
                              Icon(
                                Icons.Rounded.ArrowDownward,
                                contentDescription = "Move down",
                                tint = acrylic.secondaryText,
                                modifier = Modifier.size(18.dp),
                              )
                            }
                          }
                          IconButton(
                            onClick = {
                              editingCustomizationSlot = index
                              showCustomizationBarEditor = true
                            },
                            modifier = Modifier.testTag("settings_replace_custom_slot_$index"),
                          ) {
                            Icon(
                              Icons.Rounded.SwapHoriz,
                              contentDescription = "Replace button",
                              tint = acrylic.accentColor,
                              modifier = Modifier.size(20.dp),
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }

            SettingsSection.DOCK -> {
              val combinedDock = state.primaryDockApps + state.secondaryDockApps
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                item(key = "dock_expand_toggle") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    SettingsToggleRow(
                      title = "Expandable 2nd Row & Quick Toggles",
                      subtitle = "Swipe up on the dock for shortcuts and brightness",
                      checked = prefs.enableExpandableDock,
                      testTag = "toggle_expandable_dock",
                      onCheckedChange = { viewModel.setEnableExpandableDock(it) },
                    )
                  }
                }

                item(key = "dock_slots_card") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                      Text(
                        text = "Customize Dock Apps (10 Slots)",
                        style = MaterialTheme.typography.titleSmall,
                        color = acrylic.primaryText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                      )
                      combinedDock.forEachIndexed { index, app ->
                        val slotGroup = if (index < 5) "Row 1" else "Row 2"
                        val slotNumber = (index % 5) + 1
                        Row(
                          modifier =
                            Modifier.fillMaxWidth()
                              .padding(horizontal = 12.dp, vertical = 4.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          AppIconView(
                            label = app.label,
                            packageName = app.packageName,
                            iconBitmap = app.icon,
                            edgeColorArgb = app.edgeColorArgb,
                            isLegacyIcon = app.isLegacyIcon,
                            hasIconPackOverride = app.hasIconPackOverride,
                            iconShape = prefs.iconShape,
                            iconSize = 44.dp,
                            showLabel = false,
                            onClick = {
                              editingDockSlotIndex = index
                              showDockAppPicker = true
                            },
                          )
                          Spacer(modifier = Modifier.width(8.dp))
                          Column(modifier = Modifier.weight(1f)) {
                            Text(
                              text = app.label,
                              style = MaterialTheme.typography.bodyLarge,
                              color = acrylic.primaryText,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                              text = "$slotGroup • Slot $slotNumber",
                              style = MaterialTheme.typography.labelSmall,
                              color = acrylic.secondaryText,
                            )
                          }
                          if (index > 0) {
                            IconButton(onClick = { viewModel.moveDockSlot(index, index - 1) }) {
                              Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = "Move up",
                                tint = acrylic.secondaryText,
                                modifier = Modifier.size(18.dp),
                              )
                            }
                          }
                          if (index < combinedDock.lastIndex) {
                            IconButton(onClick = { viewModel.moveDockSlot(index, index + 1) }) {
                              Icon(
                                Icons.Rounded.ArrowDownward,
                                contentDescription = "Move down",
                                tint = acrylic.secondaryText,
                                modifier = Modifier.size(18.dp),
                              )
                            }
                          }
                          IconButton(
                            onClick = {
                              editingDockSlotIndex = index
                              showDockAppPicker = true
                            },
                          ) {
                            Icon(
                              Icons.Rounded.SwapHoriz,
                              contentDescription = "Replace slot",
                              tint = acrylic.accentColor,
                              modifier = Modifier.size(20.dp),
                            )
                          }
                        }
                        if (index == 4) {
                          HorizontalDivider(
                            color = acrylic.divider,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            SettingsSection.APP_DRAWER ->
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                item(key = "drawer_cols") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                      Text(
                        text = "Drawer Columns",
                        style = MaterialTheme.typography.titleSmall,
                        color = acrylic.primaryText,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Spacer(modifier = Modifier.height(10.dp))
                      SettingsSegmentedSelector(
                        options = listOf(4 to "4 Columns", 5 to "5 Columns"),
                        selected = prefs.drawerColumns,
                        onSelect = { viewModel.setDrawerColumns(it) },
                        modifier = Modifier.testTag("drawer_columns_selector"),
                      )
                    }
                  }
                }

                item(key = "drawer_recent_toggle") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                      SettingsToggleRow(
                        title = "Show Recent Apps Row",
                        subtitle = "Pin your 5 most recently opened apps above A–Z list",
                        checked = prefs.showRecentAppsRow,
                        testTag = "toggle_recent_apps_row",
                        onCheckedChange = { viewModel.setShowRecentAppsRow(it) },
                      )
                      HorizontalDivider(color = acrylic.divider, modifier = Modifier.padding(horizontal = 16.dp))
                      SettingsCategoryRow(
                        icon = Icons.Rounded.Lock,
                        title = "Manage Hidden Apps & Vault PIN",
                        subtitle =
                          if (prefs.hasVaultPin) "PIN protected • ${prefs.hiddenApps.size} hidden"
                          else "Set a 4-digit PIN to hide private apps",
                        testTag = "settings_manage_vault",
                        onClick = { viewModel.openVaultDialog() },
                      )
                    }
                  }
                }
              }

            SettingsSection.GESTURES ->
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                item(key = "gestures_card") {
                  FluentGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = if (acrylic.isLight) 0.78f else 0.45f,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                      SettingsToggleRow(
                        title = "Double-Tap AOD Sleep Mode",
                        subtitle = "Double-tap empty Home space for a low-brightness OLED sleep clock",
                        checked = prefs.doubleTapToLock,
                        testTag = "toggle_double_tap_lock",
                        onCheckedChange = { viewModel.setDoubleTapToLock(it) },
                      )
                      Box(
                        modifier =
                          Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                            .clip(FluentPillShape)
                            .background(Color(0x284CAF50))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                      ) {
                        Text(
                          text = "Play Protect Safe • No Accessibility Access Required",
                          style = MaterialTheme.typography.labelMedium,
                          color = Color(0xFF4CAF50),
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                      HorizontalDivider(color = acrylic.divider, modifier = Modifier.padding(horizontal = 16.dp))
                      SettingsToggleRow(
                        title = "Swipe Down for Notifications",
                        subtitle = "Pull down anywhere on Home to expand notification shade",
                        checked = prefs.swipeDownNotification,
                        testTag = "toggle_swipe_down_notifications",
                        onCheckedChange = { viewModel.setSwipeDownNotification(it) },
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

  if (showDockAppPicker && editingDockSlotIndex >= 0) {
    val row = if (editingDockSlotIndex < 5) "Row 1" else "Row 2"
    val col = (editingDockSlotIndex % 5) + 1
    DockAppPickerDialog(
      slotLabel = "$row, Slot $col",
      allApps = state.allApps,
      iconShape = prefs.iconShape,
      onSelectApp = { app -> viewModel.replaceDockSlot(editingDockSlotIndex, app.packageName) },
      onDismiss = {
        showDockAppPicker = false
        editingDockSlotIndex = -1
      },
    )
  }

  if (showCustomizationBarEditor) {
    CustomizationBarEditorDialog(
      actions = prefs.customizationBarActions,
      initialPickingSlot = editingCustomizationSlot,
      onMoveSlot = viewModel::moveCustomizationBarSlot,
      onReplaceSlot = viewModel::replaceCustomizationBarSlot,
      onResetDefault = viewModel::resetCustomizationBarActions,
      onDismiss = {
        showCustomizationBarEditor = false
        editingCustomizationSlot = null
      },
    )
  }

  if (showIconPackPicker) {
    IconPackPickerDialog(
      installedPacks = state.installedIconPacks,
      selectedPackPackage = prefs.selectedIconPackPackage,
      isLoading = state.isLoadingIconPacks,
      onSelectPack = viewModel::setSelectedIconPack,
      onRefresh = viewModel::refreshInstalledIconPacks,
      onDismiss = { showIconPackPicker = false },
    )
  }
}
