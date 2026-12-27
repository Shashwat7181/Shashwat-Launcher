package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.graphics.ImageBitmap
import com.example.data.model.AppCategory
import com.example.data.model.AppInfo
import com.example.data.model.AppShortcutItem
import com.example.data.model.HomeClockStyle
import com.example.data.model.HomeCustomizationAction
import com.example.data.model.HomeFolder
import com.example.data.model.HomeWidgetRecord
import com.example.data.model.LauncherPreferences
import com.example.data.model.PinnedApp
import com.example.data.model.PinnedShortcut
import com.example.data.model.StickyNote
import com.example.data.model.WallpaperState
import com.example.data.model.WeatherCityResult
import com.example.data.model.WeatherState
import com.example.data.model.WidgetSizePreset
import com.example.data.repository.AppRepository
import com.example.data.repository.LauncherPreferencesRepository
import com.example.data.repository.WallpaperCropSpec
import com.example.data.repository.WallpaperRepository
import java.io.File
import com.example.data.repository.WeatherRepository
import com.example.ui.components.IconShapeOption
import com.example.ui.theme.LauncherThemeMode
import com.example.util.ContactMatch
import com.example.util.ContactSearchHelper
import com.example.util.DeviceResourceStats
import com.example.util.IconPackManager
import com.example.util.InstalledIconPack
import com.example.util.LauncherShortcutHelper
import com.example.util.LayoutBackupManager
import com.example.util.ScreenTimeSummary
import com.example.util.SystemControls
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class DrawerSortMode(val displayName: String) {
  A_TO_Z("Sort A–Z"),
  Z_TO_A("Sort Z–A"),
  MOST_USED("Most Used"),
}

enum class SettingsSection(val title: String) {
  OVERVIEW("Launcher Settings"),
  WALLPAPER("Wallpaper"),
  THEME("Theme & Appearance"),
  HOME_LAYOUT("Home Screen Layout"),
  DOCK("Dock Settings"),
  APP_DRAWER("App Drawer"),
  GESTURES("Gestures"),
}

@Immutable
data class LauncherUiState(
  val preferences: LauncherPreferences = LauncherPreferences(),
  val wallpaper: WallpaperState = WallpaperState(),
  val allApps: List<AppInfo> = emptyList(),
  val visibleApps: List<AppInfo> = emptyList(),
  val hiddenAppItems: List<AppInfo> = emptyList(),
  val recentApps: List<AppInfo> = emptyList(),
  val frequentApps: List<AppInfo> = emptyList(),
  val primaryDockApps: List<AppInfo> = emptyList(),
  val secondaryDockApps: List<AppInfo> = emptyList(),
  val pinnedShortcutIcons: Map<String, ImageBitmap> = emptyMap(),
  val isDrawerOpen: Boolean = false,
  val focusSearchOnOpen: Boolean = false,
  val isSettingsOpen: Boolean = false,
  val settingsSection: SettingsSection = SettingsSection.OVERVIEW,
  val homeReturnNonce: Int = 0,
  val searchQuery: String = "",
  val selectedCategory: AppCategory = AppCategory.ALL,
  val contactMatches: List<ContactMatch> = emptyList(),
  val hasContactsPermission: Boolean = false,
  val sortMode: DrawerSortMode = DrawerSortMode.A_TO_Z,
  val isDefaultLauncher: Boolean = false,
  val isVaultDialogOpen: Boolean = false,
  val isWidgetPickerOpen: Boolean = false,
  val isSleepModeActive: Boolean = false,
  val isCustomizationBarVisible: Boolean = false,
  val isTorchOn: Boolean = false,
  val isAutoRotateOn: Boolean = false,
  val brightnessLevel: Int = 128,
  val hasWriteSettingsPermission: Boolean = false,
  val batteryPercent: Int = 100,
  val isCharging: Boolean = false,
  val deviceStats: DeviceResourceStats = DeviceResourceStats(0L, 1L, 0L, 1L),
  val screenTimeSummary: ScreenTimeSummary = ScreenTimeSummary(hasPermission = false),
  val customGreeting: String = "",
  val weather: WeatherState = WeatherState(),
  val installedIconPacks: List<InstalledIconPack> = emptyList(),
  val isLoadingIconPacks: Boolean = false,
  val snackbarMessage: String? = null,
)

/**
 * Central ViewModel coordinating Shashwat Launcher's app catalog, zero-permission
 * wallpaper engine, DataStore preferences, and Android hardware controls.
 */
class LauncherViewModel(
  application: Application,
) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val preferencesRepository = LauncherPreferencesRepository(appContext)
  private val wallpaperRepository = WallpaperRepository(appContext, preferencesRepository)
  private val appRepository = AppRepository(appContext, preferencesRepository)

  private val _uiState = MutableStateFlow(LauncherUiState())
  val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

  private var hasSeededDefaults = false
  private var hasLoadedInitialWeather = false
  @Volatile private var lastHeavyStatsRefreshMs = 0L
  private var contactSearchJob: Job? = null

  init {
    refreshSystemSnapshot(force = true)
    viewModelScope.launch { appRepository.reloadApps() }
    viewModelScope.launch { wallpaperRepository.ensureDominantColorExtracted() }

    viewModelScope.launch {
      combine(
        preferencesRepository.preferencesFlow,
        wallpaperRepository.wallpaperState,
        appRepository.apps,
      ) { prefs, wallpaper, apps ->
        Triple(prefs, wallpaper, apps)
      }.collect { (prefs, wallpaper, apps) ->
        wallpaperRepository.syncAppearance(
          dimOpacity = prefs.wallpaperDimOpacity,
          blurRadiusDp = prefs.wallpaperBlurRadiusDp,
          attribution = prefs.wallpaperAttribution,
          dominantColorArgb = prefs.wallpaperDominantColorArgb,
        )

        if (!hasSeededDefaults && apps.isNotEmpty()) {
          hasSeededDefaults = true
          seedDefaultsIfNeeded(prefs, apps)
        }
        if (!hasLoadedInitialWeather) {
          hasLoadedInitialWeather = true
          refreshWeather(
            cityName = prefs.weatherCityName,
            latitude = prefs.weatherLatitude,
            longitude = prefs.weatherLongitude,
          )
        }

        val currentSnapshot = _uiState.value
        val computed =
          withContext(Dispatchers.Default) {
            val appByPackage = apps.associateBy { it.packageName }
            val hiddenSet = prefs.hiddenApps
            val nonHidden = apps.filter { it.packageName !in hiddenSet }
            val hiddenItems = apps.filter { it.packageName in hiddenSet }
            val recent = appRepository.getRecentApps(apps, hiddenSet, limit = 5)
            val frequent =
              appRepository.getFrequentApps(apps, hiddenSet, limit = 8).ifEmpty {
                nonHidden.take(8)
              }

            val resolvedDock =
              prefs.dockApps
                .mapNotNull { pkg -> appByPackage[pkg] }
                .filter { it.packageName !in hiddenSet }
                .ifEmpty { pickDefaultDockApps(nonHidden) }

            val primaryDock = resolvedDock.take(5)
            val secondaryDock = resolvedDock.drop(5).take(5)
            val filtered =
              filterAndSortApps(
                nonHidden,
                currentSnapshot.searchQuery,
                currentSnapshot.selectedCategory,
                currentSnapshot.sortMode,
              )
            ComputedUiSlice(
              nonHidden = nonHidden,
              hiddenItems = hiddenItems,
              recent = recent,
              frequent = frequent,
              primaryDock = primaryDock,
              secondaryDock = secondaryDock,
              filtered = filtered,
            )
          }

        _uiState.update { current ->
          val finalVisible =
            if (current.searchQuery == currentSnapshot.searchQuery &&
              current.selectedCategory == currentSnapshot.selectedCategory &&
              current.sortMode == currentSnapshot.sortMode
            ) {
              computed.filtered
            } else {
              filterAndSortApps(
                computed.nonHidden,
                current.searchQuery,
                current.selectedCategory,
                current.sortMode,
              )
            }
          current.copy(
            preferences = prefs,
            wallpaper =
              wallpaper.copy(
                dimOpacity = prefs.wallpaperDimOpacity,
                blurRadius = androidx.compose.ui.unit.Dp(prefs.wallpaperBlurRadiusDp),
                attribution = prefs.wallpaperAttribution,
                dominantColorArgb = wallpaper.dominantColorArgb ?: prefs.wallpaperDominantColorArgb,
              ),
            allApps = apps,
            visibleApps = finalVisible,
            hiddenAppItems = computed.hiddenItems,
            recentApps = computed.recent,
            frequentApps = computed.frequent,
            primaryDockApps = computed.primaryDock,
            secondaryDockApps = computed.secondaryDock,
          )
        }
        refreshPinnedShortcutIcons(prefs.pinnedShortcuts)
      }
    }
  }

  private data class ComputedUiSlice(
    val nonHidden: List<AppInfo>,
    val hiddenItems: List<AppInfo>,
    val recent: List<AppInfo>,
    val frequent: List<AppInfo>,
    val primaryDock: List<AppInfo>,
    val secondaryDock: List<AppInfo>,
    val filtered: List<AppInfo>,
  )

  private fun refreshPinnedShortcutIcons(shortcuts: List<PinnedShortcut>) {
    if (shortcuts.isEmpty()) return
    val missing =
      shortcuts.filter { it.id !in _uiState.value.pinnedShortcutIcons }
    if (missing.isEmpty()) return
    viewModelScope.launch(Dispatchers.IO) {
      val loaded = mutableMapOf<String, ImageBitmap>()
      missing.forEach { pinned ->
        val bmp =
          LauncherShortcutHelper.loadPinnedShortcutIcon(
            appContext,
            pinned.packageName,
            pinned.shortcutId,
          )
        if (bmp != null) loaded[pinned.id] = bmp
      }
      if (loaded.isNotEmpty()) {
        _uiState.update { current ->
          current.copy(pinnedShortcutIcons = current.pinnedShortcutIcons + loaded)
        }
      }
    }
  }

  private fun seedDefaultsIfNeeded(prefs: LauncherPreferences, apps: List<AppInfo>) {
    viewModelScope.launch(Dispatchers.IO) {
      if (prefs.dockApps.isEmpty()) {
        val defaults = pickDefaultDockApps(apps).map { it.packageName }
        if (defaults.isNotEmpty()) {
          preferencesRepository.setDockApps(defaults)
        }
      }
      if (prefs.pinnedHomeApps.isEmpty()) {
        val cols = prefs.gridColumns.coerceIn(4, 5)
        val seedApps = apps.take(minOf(8, apps.size))
        val pinned =
          seedApps.mapIndexed { idx, app ->
            PinnedApp(
              packageName = app.packageName,
              page = 0,
              row = idx / cols,
              column = idx % cols,
            )
          }
        if (pinned.isNotEmpty()) {
          preferencesRepository.setPinnedHomeApps(pinned)
        }
      }
    }
  }

  private fun pickDefaultDockApps(apps: List<AppInfo>): List<AppInfo> {
    val preferredKeywords =
      listOf(
        listOf("dialer", "phone", "telecom"),
        listOf("messaging", "messages", "mms", "sms"),
        listOf("camera"),
        listOf("chrome", "browser", "firefox", "edge"),
        listOf("settings"),
        listOf("contacts"),
        listOf("gallery", "photos"),
        listOf("clock", "alarm"),
        listOf("calculator"),
        listOf("files", "documents", "explorer"),
      )
    val picked = mutableListOf<AppInfo>()
    val used = mutableSetOf<String>()

    for (keywords in preferredKeywords) {
      val match =
        apps.firstOrNull { app ->
          app.packageName !in used &&
            keywords.any { kw ->
              app.packageName.contains(kw, ignoreCase = true) ||
                app.label.contains(kw, ignoreCase = true)
            }
        }
      if (match != null) {
        picked.add(match)
        used.add(match.packageName)
      }
    }

    for (app in apps) {
      if (picked.size >= 10) break
      if (app.packageName !in used) {
        picked.add(app)
        used.add(app.packageName)
      }
    }
    return picked.take(10)
  }

  private fun filterAndSortApps(
    apps: List<AppInfo>,
    query: String,
    category: AppCategory,
    sortMode: DrawerSortMode,
  ): List<AppInfo> {
    val trimmed = query.trim()
    val filtered =
      if (trimmed.isEmpty()) {
        if (category == AppCategory.ALL) apps else apps.filter { it.category == category }
      } else {
        apps.filter {
          it.label.contains(trimmed, ignoreCase = true) ||
            it.packageName.contains(trimmed, ignoreCase = true)
        }
      }

    return when (sortMode) {
      DrawerSortMode.A_TO_Z -> filtered.sortedBy { it.label.lowercase() }
      DrawerSortMode.Z_TO_A -> filtered.sortedByDescending { it.label.lowercase() }
      DrawerSortMode.MOST_USED ->
        filtered.sortedWith(
          compareByDescending<AppInfo> { it.launchCount }
            .thenBy { it.label.lowercase() }
        )
    }
  }

  fun refreshSystemSnapshot(force: Boolean = false) {
    viewModelScope.launch(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val shouldReadHeavyStats = force || (now - lastHeavyStatsRefreshMs >= 25_000L)
      val currentState = _uiState.value
      val contactsPerm = ContactSearchHelper.hasContactsPermission(appContext)
      val defaultLauncher = SystemControls.isDefaultLauncher(appContext)
      val writeSettings = SystemControls.hasWriteSettingsPermission(appContext)
      val brightness = SystemControls.getSystemBrightness(appContext)
      val autoRotate = SystemControls.isAutoRotateEnabled(appContext)
      val battery = SystemControls.getBatteryPercent(appContext)
      val charging = SystemControls.isCharging(appContext)
      val resourceStats =
        if (shouldReadHeavyStats) SystemControls.readDeviceResourceStats(appContext)
        else currentState.deviceStats
      val screenTime =
        if (shouldReadHeavyStats) {
          lastHeavyStatsRefreshMs = now
          val labels = currentState.allApps.associate { it.packageName to it.label }
          SystemControls.readTodayScreenTime(appContext, labels)
        } else {
          currentState.screenTimeSummary
        }

      _uiState.update {
        if (
          it.hasContactsPermission == contactsPerm &&
            it.isDefaultLauncher == defaultLauncher &&
            it.hasWriteSettingsPermission == writeSettings &&
            it.brightnessLevel == brightness &&
            it.isAutoRotateOn == autoRotate &&
            it.batteryPercent == battery &&
            it.isCharging == charging &&
            it.deviceStats == resourceStats &&
            it.screenTimeSummary == screenTime
        ) {
          it
        } else {
          it.copy(
            hasContactsPermission = contactsPerm,
            isDefaultLauncher = defaultLauncher,
            hasWriteSettingsPermission = writeSettings,
            brightnessLevel = brightness,
            isAutoRotateOn = autoRotate,
            batteryPercent = battery,
            isCharging = charging,
            deviceStats = resourceStats,
            screenTimeSummary = screenTime,
          )
        }
      }
    }
  }

  fun openAppDrawer(focusSearch: Boolean = false) {
    _uiState.update {
      it.copy(
        isDrawerOpen = true,
        focusSearchOnOpen = focusSearch,
        isCustomizationBarVisible = false,
      )
    }
  }

  fun closeAppDrawer() {
    _uiState.update {
      it.copy(
        isDrawerOpen = false,
        focusSearchOnOpen = false,
        searchQuery = "",
        contactMatches = emptyList(),
        visibleApps =
          filterAndSortApps(
            it.allApps.filter { app -> app.packageName !in it.preferences.hiddenApps },
            "",
            it.selectedCategory,
            it.sortMode,
          ),
      )
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { current ->
      val nonHidden = current.allApps.filter { it.packageName !in current.preferences.hiddenApps }
      current.copy(
        searchQuery = query,
        visibleApps = filterAndSortApps(nonHidden, query, current.selectedCategory, current.sortMode),
      )
    }
    contactSearchJob?.cancel()
    if (query.trim().length < 2) {
      _uiState.update { it.copy(contactMatches = emptyList()) }
      return
    }
    contactSearchJob =
      viewModelScope.launch {
        delay(120L)
        val matches = ContactSearchHelper.searchContacts(appContext, query, limit = 3)
        _uiState.update {
          it.copy(
            contactMatches = matches,
            hasContactsPermission = ContactSearchHelper.hasContactsPermission(appContext),
          )
        }
      }
  }

  fun selectCategory(category: AppCategory) {
    _uiState.update { current ->
      val nonHidden = current.allApps.filter { it.packageName !in current.preferences.hiddenApps }
      current.copy(
        selectedCategory = category,
        visibleApps = filterAndSortApps(nonHidden, current.searchQuery, category, current.sortMode),
      )
    }
  }

  fun setSortMode(sortMode: DrawerSortMode) {
    _uiState.update { current ->
      val nonHidden = current.allApps.filter { it.packageName !in current.preferences.hiddenApps }
      current.copy(
        sortMode = sortMode,
        visibleApps =
          filterAndSortApps(nonHidden, current.searchQuery, current.selectedCategory, sortMode),
      )
    }
  }

  fun setCustomizationBarVisible(visible: Boolean) {
    _uiState.update { it.copy(isCustomizationBarVisible = visible) }
  }

  fun openVaultDialog() {
    _uiState.update { it.copy(isVaultDialogOpen = true, isCustomizationBarVisible = false) }
  }

  fun closeVaultDialog() {
    _uiState.update { it.copy(isVaultDialogOpen = false) }
  }

  fun openWidgetPicker() {
    _uiState.update {
      it.copy(
        isWidgetPickerOpen = true,
        isCustomizationBarVisible = false,
        isDrawerOpen = false,
      )
    }
  }

  fun closeWidgetPicker() {
    _uiState.update { it.copy(isWidgetPickerOpen = false) }
  }

  fun addHomeWidget(
    appWidgetId: Int,
    providerPackage: String,
    providerClass: String,
    sizePreset: WidgetSizePreset,
  ) {
    viewModelScope.launch {
      preferencesRepository.addHomeWidget(
        HomeWidgetRecord(
          appWidgetId = appWidgetId,
          providerPackage = providerPackage,
          providerClass = providerClass,
          sizePreset = sizePreset,
        )
      )
      _uiState.update { it.copy(isWidgetPickerOpen = false) }
      showSnackbar("Widget added to Home screen.")
    }
  }

  fun resizeHomeWidget(appWidgetId: Int, sizePreset: WidgetSizePreset) {
    viewModelScope.launch {
      preferencesRepository.updateHomeWidgetSize(appWidgetId, sizePreset)
    }
  }

  fun removeHomeWidget(appWidgetId: Int) {
    viewModelScope.launch {
      preferencesRepository.removeHomeWidget(appWidgetId)
      showSnackbar("Widget removed.")
    }
  }

  fun toggleWeatherOnHome() {
    val next = !_uiState.value.preferences.showWeatherOnHome
    viewModelScope.launch {
      preferencesRepository.setShowWeatherOnHome(next)
      if (next && _uiState.value.weather.data == null) {
        refreshWeather()
      }
      _uiState.update { it.copy(isWidgetPickerOpen = false) }
      showSnackbar(
        if (next) "Live Weather widget added to Home screen."
        else "Live Weather widget removed from Home screen."
      )
    }
  }

  fun removeWeatherFromHome() {
    viewModelScope.launch {
      preferencesRepository.setShowWeatherOnHome(false)
      showSnackbar("Live Weather widget removed from Home screen.")
    }
  }

  fun refreshWeather(
    cityName: String = _uiState.value.preferences.weatherCityName,
    latitude: Double = _uiState.value.preferences.weatherLatitude,
    longitude: Double = _uiState.value.preferences.weatherLongitude,
    region: String = "",
  ) {
    viewModelScope.launch {
      _uiState.update {
        it.copy(weather = it.weather.copy(isLoading = true, errorMessage = null))
      }
      WeatherRepository.fetchCurrentWeather(cityName, latitude, longitude, region)
        .onSuccess { data ->
          _uiState.update {
            it.copy(
              weather = it.weather.copy(data = data, isLoading = false, errorMessage = null)
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              weather =
                it.weather.copy(
                  isLoading = false,
                  errorMessage = err.message ?: "Check internet connection to refresh weather.",
                )
            )
          }
        }
    }
  }

  fun searchWeatherCities(query: String) {
    val trimmed = query.trim()
    if (trimmed.length < 2) {
      _uiState.update { it.copy(weather = it.weather.copy(cityResults = emptyList())) }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(weather = it.weather.copy(isSearchingCities = true)) }
      WeatherRepository.searchCities(trimmed)
        .onSuccess { results ->
          _uiState.update {
            it.copy(weather = it.weather.copy(cityResults = results, isSearchingCities = false))
          }
        }
        .onFailure {
          _uiState.update { it.copy(weather = it.weather.copy(isSearchingCities = false)) }
        }
    }
  }

  fun selectWeatherCity(city: WeatherCityResult) {
    viewModelScope.launch {
      preferencesRepository.setWeatherLocation(city.name, city.latitude, city.longitude)
      _uiState.update { it.copy(weather = it.weather.copy(cityResults = emptyList())) }
      refreshWeather(city.name, city.latitude, city.longitude, city.region)
      showSnackbar("Weather updated for ${city.name}.")
    }
  }

  fun selectWeatherCityByName(cityName: String) {
    val trimmed = cityName.trim()
    if (trimmed.length < 2) {
      showSnackbar("Enter at least 2 letters for a city name.")
      return
    }
    viewModelScope.launch {
      _uiState.update {
        it.copy(weather = it.weather.copy(isSearchingCities = true, errorMessage = null))
      }
      WeatherRepository.searchCities(trimmed)
        .onSuccess { results ->
          val bestMatch = results.firstOrNull()
          if (bestMatch != null) {
            preferencesRepository.setWeatherLocation(
              bestMatch.name,
              bestMatch.latitude,
              bestMatch.longitude,
            )
            _uiState.update {
              it.copy(
                weather = it.weather.copy(cityResults = emptyList(), isSearchingCities = false)
              )
            }
            refreshWeather(bestMatch.name, bestMatch.latitude, bestMatch.longitude, bestMatch.region)
            showSnackbar("Weather updated for ${bestMatch.name}.")
          } else {
            _uiState.update { it.copy(weather = it.weather.copy(isSearchingCities = false)) }
            showSnackbar("City \"$trimmed\" not found.")
          }
        }
        .onFailure {
          _uiState.update { it.copy(weather = it.weather.copy(isSearchingCities = false)) }
          showSnackbar("Check internet connection to look up \"$trimmed\".")
        }
    }
  }

  fun openSettings(section: SettingsSection = SettingsSection.OVERVIEW) {
    refreshInstalledIconPacks()
    _uiState.update {
      it.copy(
        isSettingsOpen = true,
        settingsSection = section,
        isDrawerOpen = false,
        isCustomizationBarVisible = false,
      )
    }
  }

  fun selectSettingsSection(section: SettingsSection) {
    if (section == SettingsSection.HOME_LAYOUT || section == SettingsSection.THEME) {
      refreshInstalledIconPacks()
    }
    _uiState.update { it.copy(settingsSection = section) }
  }

  fun closeSettings() {
    _uiState.update {
      it.copy(
        isSettingsOpen = false,
        settingsSection = SettingsSection.OVERVIEW,
      )
    }
  }

  fun onSystemHomePressed() {
    _uiState.update {
      it.copy(
        isDrawerOpen = false,
        focusSearchOnOpen = false,
        isSettingsOpen = false,
        settingsSection = SettingsSection.OVERVIEW,
        isVaultDialogOpen = false,
        isWidgetPickerOpen = false,
        isSleepModeActive = false,
        isCustomizationBarVisible = false,
        homeReturnNonce = it.homeReturnNonce + 1,
      )
    }
  }

  fun updateCustomGreeting(greeting: String) {
    _uiState.update { it.copy(customGreeting = greeting.trim()) }
  }

  fun launchApp(appInfo: AppInfo) {
    val launched = appRepository.launchApp(appInfo)
    if (!launched) {
      showSnackbar("Could not open ${appInfo.label}.")
    } else if (_uiState.value.isDrawerOpen) {
      closeAppDrawer()
    }
  }

  fun openAppInfo(packageName: String) {
    if (!appRepository.openAppInfoSettings(packageName)) {
      showSnackbar("Unable to open app info.")
    }
  }

  fun uninstallApp(packageName: String) {
    if (!SystemControls.uninstallApp(appContext, packageName)) {
      showSnackbar("Uninstall prompt unavailable.")
    }
  }

  fun enterSleepMode(force: Boolean = false) {
    if (!force && !_uiState.value.preferences.doubleTapToLock) return
    _uiState.update {
      it.copy(
        isSleepModeActive = true,
        isCustomizationBarVisible = false,
      )
    }
  }

  fun exitSleepMode() {
    _uiState.update { it.copy(isSleepModeActive = false) }
  }

  fun handleSwipeDownNotification() {
    if (!_uiState.value.preferences.swipeDownNotification) return
    SystemControls.expandNotificationPanel(appContext)
  }

  fun toggleTorch() {
    val nextState = !_uiState.value.isTorchOn
    if (SystemControls.setTorchEnabled(appContext, nextState)) {
      _uiState.update { it.copy(isTorchOn = nextState) }
    } else {
      showSnackbar("Flashlight is unavailable on this device.")
    }
  }

  fun toggleAutoRotate() {
    if (!SystemControls.hasWriteSettingsPermission(appContext)) {
      SystemControls.openWriteSettings(appContext)
      showSnackbar("Allow 'Modify system settings' to control Auto-Rotate.")
      return
    }
    val next = !_uiState.value.isAutoRotateOn
    if (SystemControls.setAutoRotateEnabled(appContext, next)) {
      _uiState.update { it.copy(isAutoRotateOn = next, hasWriteSettingsPermission = true) }
    }
  }

  fun setBrightness(level: Int) {
    val clamped = level.coerceIn(10, 255)
    _uiState.update { it.copy(brightnessLevel = clamped) }
    if (SystemControls.hasWriteSettingsPermission(appContext)) {
      SystemControls.setSystemBrightness(appContext, clamped)
    }
  }

  fun requestWriteSettings() {
    SystemControls.openWriteSettings(appContext)
  }

  fun saveWallpaperFromUri(uri: Uri) {
    viewModelScope.launch {
      wallpaperRepository.saveWallpaperFromUri(uri)
        .onSuccess { showSnackbar("Custom wallpaper applied.") }
        .onFailure { showSnackbar(it.message ?: "Could not load selected photo.") }
    }
  }

  fun applyCustomizedWallpaper(
    uri: Uri?,
    existingFilePath: String?,
    cropSpec: WallpaperCropSpec,
    dimOpacity: Float,
    autoWallpaperTint: Boolean,
  ) {
    viewModelScope.launch {
      wallpaperRepository.setDimOpacity(dimOpacity)
      preferencesRepository.setAutoWallpaperTint(autoWallpaperTint)
      val existingFile = existingFilePath?.let { File(it) }?.takeIf { it.exists() }
      val keepAttribution =
        if (uri == null) _uiState.value.wallpaper.attribution else null
      wallpaperRepository.saveWallpaperWithCrop(
        uri = uri,
        existingFile = existingFile,
        cropSpec = cropSpec,
        attributionOverride = keepAttribution,
      )
        .onSuccess { showSnackbar("Wallpaper cropped & applied.") }
        .onFailure { showSnackbar(it.message ?: "Could not apply cropped wallpaper.") }
    }
  }

  fun fetchDailyBingWallpaper() {
    viewModelScope.launch {
      wallpaperRepository.fetchDailyBingWallpaper()
        .onSuccess { title -> showSnackbar("Bing wallpaper: $title") }
        .onFailure { showSnackbar(it.message ?: "Could not fetch Bing wallpaper.") }
    }
  }

  fun clearWallpaper() {
    viewModelScope.launch {
      wallpaperRepository.clearWallpaper()
      showSnackbar("Reverted to default Fluent backdrop.")
    }
  }

  fun setWallpaperDimOpacity(value: Float) {
    viewModelScope.launch { wallpaperRepository.setDimOpacity(value) }
  }

  fun setWallpaperBlurRadiusDp(value: Float) {
    viewModelScope.launch { wallpaperRepository.setBlurRadiusDp(value) }
  }

  fun setThemeMode(mode: LauncherThemeMode) {
    viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
  }

  fun setAccentColorIndex(index: Int) {
    viewModelScope.launch { preferencesRepository.setAccentColorIndex(index) }
  }

  fun setAutoWallpaperTint(enabled: Boolean) {
    viewModelScope.launch {
      if (enabled) {
        wallpaperRepository.ensureDominantColorExtracted()
      }
      preferencesRepository.setAutoWallpaperTint(enabled)
    }
  }

  fun setHomeClockStyle(style: HomeClockStyle) {
    viewModelScope.launch { preferencesRepository.setHomeClockStyle(style) }
  }

  fun setGlassOpacity(value: Float) {
    viewModelScope.launch { preferencesRepository.setGlassOpacity(value) }
  }

  fun setGridColumns(columns: Int) {
    viewModelScope.launch { preferencesRepository.setGridColumns(columns) }
  }

  fun setGridRows(rows: Int) {
    viewModelScope.launch { preferencesRepository.setGridRows(rows) }
  }

  fun setIconSizeDp(sizeDp: Int) {
    viewModelScope.launch { preferencesRepository.setIconSizeDp(sizeDp) }
  }

  fun setIconShape(shape: IconShapeOption) {
    viewModelScope.launch { preferencesRepository.setIconShape(shape) }
  }

  fun refreshInstalledIconPacks() {
    if (_uiState.value.isLoadingIconPacks) return
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingIconPacks = true) }
      val packs = IconPackManager.queryInstalledIconPacks(appContext)
      _uiState.update { it.copy(installedIconPacks = packs, isLoadingIconPacks = false) }
    }
  }

  fun setSelectedIconPack(packageName: String?) {
    viewModelScope.launch {
      preferencesRepository.setSelectedIconPack(packageName)
      val label =
        if (packageName.isNullOrBlank()) {
          "Restored One UI 7 built-in icons."
        } else {
          val packName =
            _uiState.value.installedIconPacks.firstOrNull { it.packageName == packageName }?.label
              ?: packageName
          "Applied $packName icon pack."
        }
      showSnackbar(label)
    }
  }

  fun setShowAppLabels(show: Boolean) {
    viewModelScope.launch { preferencesRepository.setShowAppLabels(show) }
  }

  fun setDoubleTapToLock(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setDoubleTapToLock(enabled) }
  }

  fun setSwipeDownNotification(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setSwipeDownNotification(enabled) }
  }

  fun setShowStatusBar(show: Boolean) {
    viewModelScope.launch { preferencesRepository.setShowStatusBar(show) }
  }

  fun setEnableExpandableDock(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setEnableExpandableDock(enabled) }
  }

  fun setDrawerColumns(columns: Int) {
    viewModelScope.launch { preferencesRepository.setDrawerColumns(columns) }
  }

  fun setShowRecentAppsRow(show: Boolean) {
    viewModelScope.launch { preferencesRepository.setShowRecentAppsRow(show) }
  }

  fun moveDockSlot(fromIndex: Int, toIndex: Int) {
    viewModelScope.launch {
      val current =
        (_uiState.value.primaryDockApps + _uiState.value.secondaryDockApps)
          .map { it.packageName }
          .toMutableList()
      if (fromIndex in current.indices && toIndex in current.indices && fromIndex != toIndex) {
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        preferencesRepository.setDockApps(current)
      }
    }
  }

  fun replaceDockSlot(slotIndex: Int, packageName: String) {
    viewModelScope.launch {
      val current =
        (_uiState.value.primaryDockApps + _uiState.value.secondaryDockApps)
          .map { it.packageName }
          .toMutableList()
      current.remove(packageName)
      val safeIndex = slotIndex.coerceIn(0, current.size)
      if (slotIndex in current.indices) {
        current[slotIndex] = packageName
      } else {
        current.add(safeIndex, packageName)
      }
      preferencesRepository.setDockApps(current.take(LauncherPreferencesRepository.MAX_DOCK_APPS))
    }
  }

  fun moveCustomizationBarSlot(fromIndex: Int, toIndex: Int) {
    viewModelScope.launch {
      val current = _uiState.value.preferences.customizationBarActions.toMutableList()
      if (fromIndex in current.indices && toIndex in current.indices && fromIndex != toIndex) {
        val moved = current.removeAt(fromIndex)
        current.add(toIndex, moved)
        preferencesRepository.setCustomizationBarActions(current)
      }
    }
  }

  fun replaceCustomizationBarSlot(slotIndex: Int, action: HomeCustomizationAction) {
    viewModelScope.launch {
      val current = _uiState.value.preferences.customizationBarActions.toMutableList()
      if (slotIndex !in current.indices) return@launch
      val existingIndex = current.indexOf(action)
      if (existingIndex == slotIndex) return@launch
      if (existingIndex in current.indices) {
        val displaced = current[slotIndex]
        current[slotIndex] = action
        current[existingIndex] = displaced
      } else {
        current[slotIndex] = action
      }
      preferencesRepository.setCustomizationBarActions(current)
    }
  }

  fun resetCustomizationBarActions() {
    viewModelScope.launch {
      preferencesRepository.setCustomizationBarActions(HomeCustomizationAction.DEFAULT_BAR_ACTIONS)
      showSnackbar("Customization bar reset to default.")
    }
  }

  fun pinToHome(packageName: String) {
    viewModelScope.launch {
      val prefs = _uiState.value.preferences
      val cols = prefs.gridColumns.coerceIn(4, 5)
      val rows = prefs.gridRows.coerceIn(5, 6)
      val occupied = prefs.pinnedHomeApps.map { it.row to it.column }.toSet()
      var targetRow = -1
      var targetCol = -1
      outer@ for (r in 0 until rows) {
        for (c in 0 until cols) {
          if ((r to c) !in occupied) {
            targetRow = r
            targetCol = c
            break@outer
          }
        }
      }
      if (targetRow >= 0 && targetCol >= 0) {
        preferencesRepository.pinHomeApp(PinnedApp(packageName, page = 0, row = targetRow, column = targetCol))
        showSnackbar("Pinned to Home screen.")
      } else {
        showSnackbar("Home grid is full. Remove an app first.")
      }
    }
  }

  fun unpinFromHome(packageName: String) {
    viewModelScope.launch {
      preferencesRepository.unpinHomeApp(packageName)
      showSnackbar("Removed from Home screen.")
    }
  }

  fun swapPinnedHomeApps(firstPackage: String, secondPackage: String) {
    viewModelScope.launch {
      val current = _uiState.value.preferences.pinnedHomeApps.toMutableList()
      val idxA = current.indexOfFirst { it.packageName == firstPackage }
      val idxB = current.indexOfFirst { it.packageName == secondPackage }
      if (idxA in current.indices && idxB in current.indices && idxA != idxB) {
        val a = current[idxA]
        val b = current[idxB]
        current[idxA] = a.copy(row = b.row, column = b.column, page = b.page)
        current[idxB] = b.copy(row = a.row, column = a.column, page = a.page)
        preferencesRepository.setPinnedHomeApps(current)
      }
    }
  }

  fun pinToDock(packageName: String) {
    viewModelScope.launch {
      val current = _uiState.value.preferences.dockApps.toMutableList()
      current.remove(packageName)
      current.add(0, packageName)
      preferencesRepository.setDockApps(current.take(LauncherPreferencesRepository.MAX_DOCK_APPS))
      showSnackbar("Pinned to Dock.")
    }
  }

  fun launchShortcut(packageName: String, shortcutId: String) {
    val launched = LauncherShortcutHelper.startShortcut(appContext, packageName, shortcutId)
    if (!launched) {
      showSnackbar("Could not open shortcut.")
    } else if (_uiState.value.isDrawerOpen) {
      closeAppDrawer()
    }
  }

  fun pinShortcutToHome(shortcut: AppShortcutItem) {
    viewModelScope.launch {
      val prefs = _uiState.value.preferences
      val id = "${shortcut.packageName}::${shortcut.shortcutId}"
      val pinned =
        PinnedShortcut(
          id = id,
          packageName = shortcut.packageName,
          shortcutId = shortcut.shortcutId,
          label = shortcut.label,
          page = 0,
          row = 0,
          column = 0,
        )
      preferencesRepository.pinShortcut(pinned)
      shortcut.icon?.let { bmp ->
        _uiState.update { current ->
          current.copy(pinnedShortcutIcons = current.pinnedShortcutIcons + (id to bmp))
        }
      }
      showSnackbar("Pinned \"${shortcut.label}\" to Home screen.")
    }
  }

  fun unpinShortcutFromHome(id: String) {
    viewModelScope.launch {
      preferencesRepository.unpinShortcut(id)
      showSnackbar("Removed shortcut from Home screen.")
    }
  }

  fun setSwipeUpShortcut(sourcePackage: String, targetPackage: String?) {
    viewModelScope.launch {
      preferencesRepository.setSwipeUpShortcut(sourcePackage, targetPackage)
      showSnackbar(
        if (targetPackage.isNullOrBlank()) "Swipe-up shortcut cleared."
        else "Swipe-up shortcut saved."
      )
    }
  }

  fun triggerSwipeUpShortcut(sourcePackage: String): Boolean {
    val targetPkg = _uiState.value.preferences.swipeUpShortcuts[sourcePackage] ?: return false
    return appRepository.launchAppByPackage(targetPkg)
  }

  fun createFolderFromDrop(sourcePackage: String, targetPackage: String) {
    if (sourcePackage == targetPackage) return
    viewModelScope.launch {
      val prefs = _uiState.value.preferences
      val targetPin = prefs.pinnedHomeApps.firstOrNull { it.packageName == targetPackage } ?: return@launch
      val folders = prefs.homeFolders.toMutableList()
      val newFolder =
        HomeFolder(
          id = UUID.randomUUID().toString(),
          title = "Folder",
          appPackages = listOf(targetPackage, sourcePackage).distinct(),
          page = targetPin.page,
          row = targetPin.row,
          column = targetPin.column,
        )
      folders.add(newFolder)
      val updatedPins =
        prefs.pinnedHomeApps.filterNot { it.packageName == sourcePackage || it.packageName == targetPackage }
      preferencesRepository.setPinnedHomeApps(updatedPins)
      preferencesRepository.setHomeFolders(folders)
      showSnackbar("Folder created.")
    }
  }

  fun addAppToFolder(folderId: String, packageName: String) {
    viewModelScope.launch {
      val prefs = _uiState.value.preferences
      val updatedFolders =
        prefs.homeFolders.map { folder ->
          if (folder.id == folderId && packageName !in folder.appPackages) {
            folder.copy(appPackages = folder.appPackages + packageName)
          } else {
            folder
          }
        }
      preferencesRepository.setHomeFolders(updatedFolders)
      preferencesRepository.unpinHomeApp(packageName)
    }
  }

  fun renameFolder(folderId: String, title: String) {
    viewModelScope.launch {
      val updated =
        _uiState.value.preferences.homeFolders.map {
          if (it.id == folderId) it.copy(title = title.trim().ifBlank { "Folder" }) else it
        }
      preferencesRepository.setHomeFolders(updated)
    }
  }

  fun removeAppFromFolder(folderId: String, packageName: String) {
    viewModelScope.launch {
      val prefs = _uiState.value.preferences
      val updatedFolders = mutableListOf<HomeFolder>()
      prefs.homeFolders.forEach { folder ->
        if (folder.id == folderId) {
          val remaining = folder.appPackages.filterNot { it == packageName }
          if (remaining.size >= 2) {
            updatedFolders.add(folder.copy(appPackages = remaining))
          } else {
            // Auto-dissolve folder if fewer than 2 apps remain
            remaining.forEach { pinToHome(it) }
          }
        } else {
          updatedFolders.add(folder)
        }
      }
      preferencesRepository.setHomeFolders(updatedFolders)
      pinToHome(packageName)
    }
  }

  fun dissolveFolder(folderId: String) {
    viewModelScope.launch {
      val prefs = _uiState.value.preferences
      val target = prefs.homeFolders.firstOrNull { it.id == folderId } ?: return@launch
      preferencesRepository.setHomeFolders(prefs.homeFolders.filterNot { it.id == folderId })
      target.appPackages.forEach { pkg -> pinToHome(pkg) }
      showSnackbar("Folder ungrouped.")
    }
  }

  fun exportLayoutBackup(uri: Uri) {
    viewModelScope.launch {
      val json = preferencesRepository.exportBackupJson()
      LayoutBackupManager.writeJsonToUri(appContext, uri, json)
        .onSuccess { showSnackbar("Layout backup exported successfully.") }
        .onFailure { showSnackbar(it.message ?: "Export failed.") }
    }
  }

  fun importLayoutBackup(uri: Uri) {
    viewModelScope.launch {
      LayoutBackupManager.readJsonFromUri(appContext, uri)
        .onSuccess { raw ->
          preferencesRepository.importBackupJson(raw)
            .onSuccess { showSnackbar("Layout backup restored.") }
            .onFailure { showSnackbar(it.message ?: "Invalid backup file.") }
        }
        .onFailure { showSnackbar(it.message ?: "Could not read backup file.") }
    }
  }

  fun hideApp(packageName: String) {
    viewModelScope.launch {
      preferencesRepository.hideApp(packageName)
      preferencesRepository.unpinHomeApp(packageName)
      showSnackbar("App moved to Hidden Vault.")
    }
  }

  fun unhideApp(packageName: String) {
    viewModelScope.launch {
      preferencesRepository.unhideApp(packageName)
      showSnackbar("App restored to drawer.")
    }
  }

  suspend fun setVaultPin(pin: String): Boolean = preferencesRepository.setVaultPin(pin)

  suspend fun verifyVaultPin(pin: String): Boolean = preferencesRepository.verifyVaultPin(pin)

  fun clearVaultPin() {
    viewModelScope.launch { preferencesRepository.clearVaultPin() }
  }

  fun addStickyNote(text: String, colorHex: Long) {
    if (text.isBlank()) return
    viewModelScope.launch { preferencesRepository.addStickyNote(text, colorHex) }
  }

  fun updateStickyNote(note: StickyNote) {
    if (note.text.isBlank()) return
    viewModelScope.launch { preferencesRepository.updateStickyNote(note) }
  }

  fun deleteStickyNote(noteId: String) {
    viewModelScope.launch { preferencesRepository.deleteStickyNote(noteId) }
  }

  fun showSnackbar(message: String) {
    _uiState.update { it.copy(snackbarMessage = message) }
  }

  fun consumeSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  override fun onCleared() {
    appRepository.dispose()
    super.onCleared()
  }

  companion object {
    fun factory(application: Application): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return LauncherViewModel(application) as T
        }
      }
  }
}
