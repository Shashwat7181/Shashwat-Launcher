package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import android.app.Activity
import android.appwidget.AppWidgetProviderInfo
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.model.WidgetSizePreset
import com.example.ui.components.AodSleepOverlay
import com.example.ui.components.DefaultWallpaperCanvas
import com.example.ui.components.HiddenAppsVaultDialog
import com.example.ui.components.WallpaperCropEditorDialog
import com.example.ui.components.WidgetPickerSheet
import com.example.ui.viewmodel.LauncherUiState
import com.example.ui.viewmodel.LauncherViewModel
import com.example.ui.viewmodel.SettingsSection
import com.example.util.AppLaunchAnimator
import com.example.util.LauncherWidgetHost
import com.example.util.SystemControls
import com.example.util.WidgetPickerItem
import java.io.File
import kotlinx.coroutines.launch

/**
 * Full edge-to-edge root canvas of Shashwat Launcher.
 *
 * Layer stack:
 * 1. Root wallpaper layer (DefaultWallpaperCanvas fallback + Coil AsyncImage
 *    loading internal shashwat_wallpaper.jpg with optional API 31+ blur and dim scrim).
 * 2. HorizontalPager: Page 0 (Left Glance Feed) and Page 1 (Main Home Screen, default).
 * 3. Spring-animated App Drawer overlay, Launcher Settings screen, Hidden Vault PIN dialog,
 *    and Fluent snackbars.
 */
@Composable
fun LauncherRootScreen(
  state: LauncherUiState,
  viewModel: LauncherViewModel,
  widgetHost: LauncherWidgetHost,
) {
  val context = LocalContext.current
  val hostView = LocalView.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val pagerState = rememberPagerState(initialPage = 1, pageCount = { 2 })
  val snackbarHostState = remember { SnackbarHostState() }

  DisposableEffect(hostView) {
    AppLaunchAnimator.registerHostView(hostView)
    onDispose { AppLaunchAnimator.clearHostView(hostView) }
  }

  var pendingCropSourceUri by remember { mutableStateOf<Uri?>(null) }
  var pendingCropExistingPath by remember { mutableStateOf<String?>(null) }

  // Zero-permission Android Photo Picker (opens interactive crop & customize editor before applying)
  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
      if (uri != null) {
        pendingCropExistingPath = null
        pendingCropSourceUri = uri
      }
    }

  val defaultHomeLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartActivityForResult(),
    ) {
      viewModel.refreshSystemSnapshot()
    }

  val exportBackupLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
      if (uri != null) {
        viewModel.exportLayoutBackup(uri)
      }
    }

  val importBackupLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
      if (uri != null) {
        viewModel.importLayoutBackup(uri)
      }
    }

  var pendingWidgetId by remember { mutableStateOf<Int?>(null) }
  var pendingWidgetInfo by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

  fun defaultSizePresetFor(info: AppWidgetProviderInfo): WidgetSizePreset {
    val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
    val minHeightDp = (info.minHeight / density).toInt()
    return when {
      minHeightDp <= 125 -> WidgetSizePreset.SMALL
      minHeightDp <= 220 -> WidgetSizePreset.MEDIUM
      else -> WidgetSizePreset.TALL
    }
  }

  fun finalizeWidgetAdd(appWidgetId: Int, info: AppWidgetProviderInfo) {
    val component = info.provider
    if (component == null) {
      widgetHost.deleteWidgetId(appWidgetId)
      pendingWidgetId = null
      pendingWidgetInfo = null
      viewModel.showSnackbar("Unable to add widget.")
      return
    }
    viewModel.addHomeWidget(
      appWidgetId = appWidgetId,
      providerPackage = component.packageName,
      providerClass = component.className,
      sizePreset = defaultSizePresetFor(info),
    )
    pendingWidgetId = null
    pendingWidgetInfo = null
  }

  val configureWidgetLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
      val widgetId = pendingWidgetId
      val info = pendingWidgetInfo
      if (result.resultCode == Activity.RESULT_OK && widgetId != null && info != null) {
        finalizeWidgetAdd(widgetId, info)
      } else {
        if (widgetId != null) widgetHost.deleteWidgetId(widgetId)
        pendingWidgetId = null
        pendingWidgetInfo = null
      }
    }

  fun proceedAfterBind(appWidgetId: Int, info: AppWidgetProviderInfo) {
    val configureIntent = widgetHost.createConfigureIntent(context, appWidgetId, info)
    if (configureIntent != null) {
      try {
        pendingWidgetId = appWidgetId
        pendingWidgetInfo = info
        configureWidgetLauncher.launch(configureIntent)
      } catch (_: Exception) {
        finalizeWidgetAdd(appWidgetId, info)
      }
    } else {
      finalizeWidgetAdd(appWidgetId, info)
    }
  }

  val bindWidgetLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
      val widgetId = pendingWidgetId
      val info = pendingWidgetInfo
      if (result.resultCode == Activity.RESULT_OK && widgetId != null && info != null) {
        proceedAfterBind(widgetId, info)
      } else {
        if (widgetId != null) widgetHost.deleteWidgetId(widgetId)
        pendingWidgetId = null
        pendingWidgetInfo = null
      }
    }

  val onSelectWidgetFromPicker: (WidgetPickerItem) -> Unit = { item ->
    val component = item.providerInfo.provider
    if (component == null) {
      viewModel.showSnackbar("Widget provider unavailable.")
    } else {
      val appWidgetId = widgetHost.allocateWidgetId()
      val boundImmediately = widgetHost.tryBindWidget(appWidgetId, component)
      if (boundImmediately) {
        proceedAfterBind(appWidgetId, item.providerInfo)
      } else {
        try {
          pendingWidgetId = appWidgetId
          pendingWidgetInfo = item.providerInfo
          bindWidgetLauncher.launch(widgetHost.createBindIntent(appWidgetId, component))
        } catch (_: Exception) {
          widgetHost.deleteWidgetId(appWidgetId)
          pendingWidgetId = null
          pendingWidgetInfo = null
          viewModel.showSnackbar("Could not request widget permission.")
        }
      }
    }
  }

  val launchWallpaperPicker: () -> Unit = {
    photoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    )
  }

  val requestDefaultLauncher: () -> Unit = {
    try {
      defaultHomeLauncher.launch(SystemControls.createDefaultHomeIntent(context))
    } catch (_: Exception) {
      SystemControls.openHomeSettingsFallback(context)
    }
  }

  // Smoothly return to Page 1 (Center Home Screen) whenever the system Home button is pressed
  LaunchedEffect(state.homeReturnNonce) {
    if (state.homeReturnNonce > 0 && pagerState.currentPage != 1) {
      pagerState.animateScrollToPage(1)
    }
  }

  // Always keep Back inside the launcher and return smoothly to Center Home Screen
  BackHandler(enabled = true) {
    when {
      pendingCropSourceUri != null || pendingCropExistingPath != null -> {
        pendingCropSourceUri = null
        pendingCropExistingPath = null
      }
      state.isSleepModeActive -> viewModel.exitSleepMode()
      state.isWidgetPickerOpen -> viewModel.closeWidgetPicker()
      state.isVaultDialogOpen -> viewModel.closeVaultDialog()
      state.isSettingsOpen && state.settingsSection != SettingsSection.OVERVIEW ->
        viewModel.selectSettingsSection(SettingsSection.OVERVIEW)
      state.isSettingsOpen -> viewModel.closeSettings()
      state.isDrawerOpen -> viewModel.closeAppDrawer()
      state.isCustomizationBarVisible -> viewModel.setCustomizationBarVisible(false)
      pagerState.currentPage != 1 -> scope.launch { pagerState.animateScrollToPage(1) }
      else -> Unit // Home launcher stays resident without closing on Back
    }
  }

  // Display Fluent snackbars
  LaunchedEffect(state.snackbarMessage) {
    val message = state.snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(
      message = message,
      duration = SnackbarDuration.Short,
    )
    viewModel.consumeSnackbar()
  }

  val wallpaper = state.wallpaper
  val customFile =
    remember(wallpaper.filePath, wallpaper.versionTimestamp) {
      wallpaper.filePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
    }
  val drawerDepthSpring =
    remember {
      spring<Float>(
        dampingRatio = 0.88f,
        stiffness = 560f,
      )
    }
  val drawerDepthZoom =
    animateFloatAsState(
      targetValue = if (state.isDrawerOpen) 1.04f else 1.0f,
      animationSpec = drawerDepthSpring,
      label = "drawer_wallpaper_zoom",
    )
  val drawerDimAlpha =
    animateFloatAsState(
      targetValue = if (state.isDrawerOpen) 0.55f else 0f,
      animationSpec = drawerDepthSpring,
      label = "drawer_wallpaper_dim",
    )

  Box(modifier = Modifier.fillMaxSize()) {
    // 1. Root Wallpaper Layer with GPU Pager Parallax + Fast 720p RGB_565 Rendering
    Box(
      modifier =
        Modifier.fillMaxSize().graphicsLayer {
          val pageProgress =
            (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
          val parallaxSpan = size.width * 0.045f
          val baseParallaxScale = 1.09f
          val finalScale = baseParallaxScale * drawerDepthZoom.value
          scaleX = finalScale
          scaleY = finalScale
          translationX = (0.5f - pageProgress) * parallaxSpan
        },
    ) {
      if (customFile == null) {
        DefaultWallpaperCanvas(
          scrimAlpha = wallpaper.dimOpacity,
          modifier = Modifier.fillMaxSize(),
        )
      }

      if (customFile != null) {
        val imageRequest =
          remember(customFile, wallpaper.versionTimestamp) {
            ImageRequest.Builder(context)
              .data(customFile)
              .bitmapConfig(android.graphics.Bitmap.Config.ARGB_8888)
              .size(coil.size.Size.ORIGINAL)
              .memoryCacheKey("shashwat_wp_${wallpaper.versionTimestamp}")
              .diskCacheKey("shashwat_wp_${wallpaper.versionTimestamp}")
              .crossfade(false)
              .build()
          }
        AsyncImage(
          model = imageRequest,
          contentDescription = "Launcher wallpaper",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )

        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(Color.Black.copy(alpha = wallpaper.dimOpacity.coerceIn(0f, 0.80f))),
        )
      }
    }

    // Fast GPU-composited dark scrim drawn only when opening/closing the App Drawer
    Box(
      modifier =
        Modifier.fillMaxSize().drawBehind {
          val a = drawerDimAlpha.value
          if (a > 0.002f) {
            drawRect(color = Color.Black, alpha = a)
          }
        },
    )

    // 2. Foreground Pager: Page 0 = Glance Feed, Page 1 = Home Screen
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxSize(),
    ) { page ->
      when (page) {
        0 ->
          GlanceFeedPage(
            state = state,
            onLaunchApp = viewModel::launchApp,
            onAddNote = viewModel::addStickyNote,
            onUpdateNote = viewModel::updateStickyNote,
            onDeleteNote = viewModel::deleteStickyNote,
            onRefreshSystemStats = { viewModel.refreshSystemSnapshot(force = true) },
            onOpenWallpaperPicker = { viewModel.openSettings(SettingsSection.WALLPAPER) },
            onOpenSettings = { viewModel.openSettings(SettingsSection.OVERVIEW) },
            onRefreshWeather = { viewModel.refreshWeather() },
            onSearchWeatherCity = viewModel::searchWeatherCities,
            onSelectWeatherCity = viewModel::selectWeatherCity,
            onApplyWeatherCityName = viewModel::selectWeatherCityByName,
            onToggleWeatherOnHome = viewModel::toggleWeatherOnHome,
          )

        1 ->
          HomeWorkspacePage(
            state = state,
            widgetHost = widgetHost,
            currentPage = pagerState.currentPage,
            onSwipeUpOpenDrawer = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              viewModel.openAppDrawer(focusSearch = false)
            },
            onSwipeDownNotifications = viewModel::handleSwipeDownNotification,
            onDoubleTapEmptySpace = viewModel::enterSleepMode,
            onOpenSearch = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              viewModel.openAppDrawer(focusSearch = true)
            },
            onLaunchApp = viewModel::launchApp,
            onLaunchShortcut = viewModel::launchShortcut,
            onPinShortcutToHome = viewModel::pinShortcutToHome,
            onUnpinShortcut = viewModel::unpinShortcutFromHome,
            onPinToDock = viewModel::pinToDock,
            onHideApp = viewModel::hideApp,
            onRequestDefaultLauncher = requestDefaultLauncher,
            onUnpinFromHome = viewModel::unpinFromHome,
            onSwapPinnedApps = viewModel::swapPinnedHomeApps,
            onCreateFolder = viewModel::createFolderFromDrop,
            onAddAppToFolder = viewModel::addAppToFolder,
            onRenameFolder = viewModel::renameFolder,
            onRemoveAppFromFolder = viewModel::removeAppFromFolder,
            onDissolveFolder = viewModel::dissolveFolder,
            onSetSwipeUpShortcut = viewModel::setSwipeUpShortcut,
            onTriggerSwipeUpShortcut = viewModel::triggerSwipeUpShortcut,
            onOpenAppInfo = viewModel::openAppInfo,
            onUninstallApp = viewModel::uninstallApp,
            onUpdateGreeting = viewModel::updateCustomGreeting,
            onSetCustomizationBarVisible = viewModel::setCustomizationBarVisible,
            onOpenWallpaperPicker = { viewModel.openSettings(SettingsSection.WALLPAPER) },
            onOpenThemes = { viewModel.openSettings(SettingsSection.THEME) },
            onOpenWidgets = viewModel::openWidgetPicker,
            onResizeWidget = viewModel::resizeHomeWidget,
            onRemoveWidget = { appWidgetId ->
              widgetHost.deleteWidgetId(appWidgetId)
              viewModel.removeHomeWidget(appWidgetId)
            },
            onOpenHiddenVault = viewModel::openVaultDialog,
            onOpenSettings = { viewModel.openSettings(SettingsSection.OVERVIEW) },
            onFetchBingWallpaper = viewModel::fetchDailyBingWallpaper,
            onEnterSleepMode = { viewModel.enterSleepMode(force = true) },
            onOpenHomeLayoutSettings = { viewModel.openSettings(SettingsSection.HOME_LAYOUT) },
            onOpenDockSettings = { viewModel.openSettings(SettingsSection.DOCK) },
            onOpenGesturesSettings = { viewModel.openSettings(SettingsSection.GESTURES) },
            onMoveCustomizationSlot = viewModel::moveCustomizationBarSlot,
            onReplaceCustomizationSlot = viewModel::replaceCustomizationBarSlot,
            onResetCustomizationSlots = viewModel::resetCustomizationBarActions,
            onToggleTorch = viewModel::toggleTorch,
            onToggleAutoRotate = viewModel::toggleAutoRotate,
            onBrightnessChange = viewModel::setBrightness,
            onRequestWriteSettings = viewModel::requestWriteSettings,
            onRefreshWeather = { viewModel.refreshWeather() },
            onSearchWeatherCity = viewModel::searchWeatherCities,
            onSelectWeatherCity = viewModel::selectWeatherCity,
            onApplyWeatherCityName = viewModel::selectWeatherCityByName,
            onRemoveWeather = viewModel::removeWeatherFromHome,
          )
      }
    }

    // 3. Persistent Fluent App Drawer Layer (stays mounted in memory, GPU-slid for zero GC hang)
    val drawerOpenProgress = remember { Animatable(0f) }
    val drawerContainerHeightHolder = remember { floatArrayOf(2400f) }
    val skipNextCloseAnimHolder = remember { booleanArrayOf(false) }
    val currentDrawerOpen by rememberUpdatedState(state.isDrawerOpen)

    LaunchedEffect(state.isDrawerOpen) {
      if (state.isDrawerOpen) {
        skipNextCloseAnimHolder[0] = false
        drawerOpenProgress.animateTo(
          targetValue = 1f,
          animationSpec =
            spring(
              dampingRatio = 0.88f,
              stiffness = 560f,
            ),
        )
      } else if (skipNextCloseAnimHolder[0]) {
        skipNextCloseAnimHolder[0] = false
        drawerOpenProgress.snapTo(0f)
      } else {
        drawerOpenProgress.animateTo(
          targetValue = 0f,
          animationSpec =
            spring(
              dampingRatio = 0.90f,
              stiffness = 620f,
            ),
        )
      }
    }

    val isDrawerInteractive by remember {
      derivedStateOf { currentDrawerOpen || drawerOpenProgress.value > 0.002f }
    }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .onSizeChanged { sz ->
            if (sz.height > 0) drawerContainerHeightHolder[0] = sz.height.toFloat()
          }
          .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) {
              // Keep subtree composed in memory, and omit RenderNode placement when closed so GPU skips offscreen work
              if (isDrawerInteractive) {
                placeable.placeRelative(0, 0)
              }
            }
          }
          .graphicsLayer {
            val progress = drawerOpenProgress.value.coerceIn(0f, 1f)
            translationY = (1f - progress) * drawerContainerHeightHolder[0]
          },
    ) {
      AppDrawerSheet(
        state = state,
        isOpen = state.isDrawerOpen,
        onQueryChange = viewModel::updateSearchQuery,
        onCategorySelect = viewModel::selectCategory,
        onSortModeChange = viewModel::setSortMode,
        onLaunchApp = viewModel::launchApp,
        onLaunchShortcut = viewModel::launchShortcut,
        onPinShortcutToHome = viewModel::pinShortcutToHome,
        onRequestDefaultLauncher = requestDefaultLauncher,
        onPinToHome = viewModel::pinToHome,
        onPinToDock = viewModel::pinToDock,
        onHideApp = viewModel::hideApp,
        onOpenAppInfo = viewModel::openAppInfo,
        onUninstallApp = viewModel::uninstallApp,
        onOpenHiddenVault = viewModel::openVaultDialog,
        onOpenSettings = { viewModel.openSettings(SettingsSection.OVERVIEW) },
        onDismiss = viewModel::closeAppDrawer,
        onDismissImmediate = {
          skipNextCloseAnimHolder[0] = true
          scope.launch { drawerOpenProgress.snapTo(0f) }
          viewModel.closeAppDrawer()
        },
      )
    }

    // 4. Full Fluent Launcher Settings Overlay
    AnimatedVisibility(
      visible = state.isSettingsOpen,
      enter =
        slideInVertically(
          initialOffsetY = { it / 2 },
          animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        ) + fadeIn(),
      exit =
        slideOutVertically(
          targetOffsetY = { it / 2 },
          animationSpec = spring(stiffness = Spring.StiffnessMedium),
        ) + fadeOut(),
    ) {
      LauncherSettingsScreen(
        state = state,
        viewModel = viewModel,
        onPickWallpaper = launchWallpaperPicker,
        onCustomizeCurrentWallpaper = {
          val path = state.wallpaper.filePath
          if (!path.isNullOrBlank()) {
            pendingCropSourceUri = null
            pendingCropExistingPath = path
          }
        },
        onExportBackup = {
          exportBackupLauncher.launch("shashwat_launcher_backup.json")
        },
        onImportBackup = {
          importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        },
        onRequestDefaultLauncher = requestDefaultLauncher,
        onBack = {
          if (state.settingsSection != SettingsSection.OVERVIEW) {
            viewModel.selectSettingsSection(SettingsSection.OVERVIEW)
          } else {
            viewModel.closeSettings()
          }
        },
      )
    }

    // 5. Hidden Apps Vault PIN Dialog
    if (state.isVaultDialogOpen) {
      HiddenAppsVaultDialog(
        hasVaultPin = state.preferences.hasVaultPin,
        hiddenApps = state.hiddenAppItems,
        iconShape = state.preferences.iconShape,
        onSetPin = viewModel::setVaultPin,
        onVerifyPin = viewModel::verifyVaultPin,
        onResetPin = viewModel::clearVaultPin,
        onLaunchApp = viewModel::launchApp,
        onUnhideApp = viewModel::unhideApp,
        onDismiss = viewModel::closeVaultDialog,
      )
    }

    // 5b. Fluent Widgets Picker Bottom Sheet
    if (state.isWidgetPickerOpen) {
      WidgetPickerSheet(
        widgetHost = widgetHost,
        weatherState = state.weather,
        configuredWeatherCity = state.preferences.weatherCityName,
        isWeatherOnHome = state.preferences.showWeatherOnHome,
        onToggleWeatherOnHome = viewModel::toggleWeatherOnHome,
        onSelectWidget = onSelectWidgetFromPicker,
        onDismiss = viewModel::closeWidgetPicker,
      )
    }

    // 6. Snackbar Host
    SnackbarHost(
      hostState = snackbarHostState,
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(bottom = 96.dp, start = 16.dp, end = 16.dp),
    )

    // 7. Play Protect-Safe OLED AOD Sleep Mode Overlay
    AnimatedVisibility(
      visible = state.isSleepModeActive,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      AodSleepOverlay(
        batteryPercent = state.batteryPercent,
        isCharging = state.isCharging,
        restoreStatusBar = state.preferences.showStatusBar,
        onWake = viewModel::exitSleepMode,
      )
    }

    // 8. Interactive Wallpaper Crop & Customize Editor
    if (pendingCropSourceUri != null || pendingCropExistingPath != null) {
      WallpaperCropEditorDialog(
        sourceUri = pendingCropSourceUri,
        existingFilePath = pendingCropExistingPath,
        initialDimOpacity = state.preferences.wallpaperDimOpacity,
        initialAutoTint = state.preferences.autoWallpaperTint,
        onApply = { cropSpec, dimOpacity, autoTint ->
          val uri = pendingCropSourceUri
          val existing = pendingCropExistingPath
          pendingCropSourceUri = null
          pendingCropExistingPath = null
          viewModel.applyCustomizedWallpaper(
            uri = uri,
            existingFilePath = existing,
            cropSpec = cropSpec,
            dimOpacity = dimOpacity,
            autoWallpaperTint = autoTint,
          )
        },
        onDismiss = {
          pendingCropSourceUri = null
          pendingCropExistingPath = null
        },
      )
    }
  }
}
