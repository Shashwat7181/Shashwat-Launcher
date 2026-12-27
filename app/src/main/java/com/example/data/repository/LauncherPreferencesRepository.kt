package com.example.data.repository

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppUsageStat
import com.example.data.model.HomeClockStyle
import com.example.data.model.HomeCustomizationAction
import com.example.data.model.HomeFolder
import com.example.data.model.HomeWidgetRecord
import com.example.data.model.LauncherPreferences
import com.example.data.model.PinnedApp
import com.example.data.model.PinnedShortcut
import com.example.data.model.StickyNote
import com.example.data.model.WidgetSizePreset
import com.example.ui.components.IconShapeOption
import com.example.ui.theme.FluentAccentColor
import com.example.ui.theme.LauncherThemeMode
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.shashwatDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "shashwat_launcher_prefs")

/**
 * Reactive Preferences DataStore repository storing all Shashwat Launcher settings,
 * layout pins, sticky notes, hidden app vault PIN hash, and local app usage telemetry.
 */
class LauncherPreferencesRepository(
  private val context: Context,
) {
  private val dataStore = context.applicationContext.shashwatDataStore

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACCENT_COLOR_INDEX = intPreferencesKey("accent_color_index")
    val AUTO_WALLPAPER_TINT = booleanPreferencesKey("auto_wallpaper_tint")
    val WALLPAPER_DOMINANT_COLOR_ARGB = longPreferencesKey("wallpaper_dominant_color_argb")
    val HOME_CLOCK_STYLE = stringPreferencesKey("home_clock_style")
    val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
    val GRID_COLUMNS = intPreferencesKey("grid_columns")
    val GRID_ROWS = intPreferencesKey("grid_rows")
    val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
    val ICON_SHAPE = stringPreferencesKey("icon_shape")
    val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
    val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
    val DOCK_APPS_JSON = stringPreferencesKey("dock_apps_json")
    val PINNED_HOME_APPS_JSON = stringPreferencesKey("pinned_home_apps_json")
    val PINNED_SHORTCUTS_JSON = stringPreferencesKey("pinned_shortcuts_json")
    val HOME_FOLDERS_JSON = stringPreferencesKey("home_folders_json")
    val HOME_WIDGETS_JSON = stringPreferencesKey("home_widgets_json")
    val SHOW_WEATHER_ON_HOME = booleanPreferencesKey("show_weather_on_home")
    val WEATHER_CITY_NAME = stringPreferencesKey("weather_city_name")
    val WEATHER_LATITUDE = doublePreferencesKey("weather_latitude")
    val WEATHER_LONGITUDE = doublePreferencesKey("weather_longitude")
    val SWIPE_UP_SHORTCUTS_JSON = stringPreferencesKey("swipe_up_shortcuts_json")
    val HIDDEN_APPS = stringSetPreferencesKey("hidden_apps")
    val HIDDEN_VAULT_PIN = stringPreferencesKey("hidden_vault_pin")
    val STICKY_NOTES_JSON = stringPreferencesKey("sticky_notes_json")
    val DOUBLE_TAP_TO_LOCK = booleanPreferencesKey("double_tap_to_lock")
    val SWIPE_DOWN_NOTIFICATION = booleanPreferencesKey("swipe_down_notification")
    val SHOW_STATUS_BAR = booleanPreferencesKey("show_status_bar")
    val ENABLE_EXPANDABLE_DOCK = booleanPreferencesKey("enable_expandable_dock")
    val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
    val SHOW_RECENT_APPS_ROW = booleanPreferencesKey("show_recent_apps_row")
    val WALLPAPER_DIM_OPACITY = floatPreferencesKey("wallpaper_dim_opacity")
    val WALLPAPER_BLUR_RADIUS_DP = floatPreferencesKey("wallpaper_blur_radius_dp")
    val WALLPAPER_ATTRIBUTION = stringPreferencesKey("wallpaper_attribution")
    val CUSTOMIZATION_BAR_ACTIONS_JSON = stringPreferencesKey("customization_bar_actions_json")
    val APP_USAGE_STATS_JSON = stringPreferencesKey("app_usage_stats_json")
  }

  val preferencesFlow: Flow<LauncherPreferences> =
    dataStore.data
      .catch { exception ->
        if (exception is IOException) {
          emit(emptyPreferences())
        } else {
          throw exception
        }
      }
      .map { prefs -> prefs.toLauncherPreferences() }
      .distinctUntilChanged()
      .flowOn(Dispatchers.Default)

  private fun Preferences.toLauncherPreferences(): LauncherPreferences {
    val themeMode =
      this[Keys.THEME_MODE]?.let { raw ->
        LauncherThemeMode.entries.firstOrNull { it.name == raw }
      } ?: LauncherThemeMode.TRANSPARENT

    val accentIndex =
      (this[Keys.ACCENT_COLOR_INDEX] ?: 0).coerceIn(0, FluentAccentColor.entries.lastIndex)

    val iconShape =
      this[Keys.ICON_SHAPE]?.let { raw ->
        IconShapeOption.entries.firstOrNull { it.name == raw }
      } ?: IconShapeOption.SQUIRCLE

    val homeClockStyle =
      this[Keys.HOME_CLOCK_STYLE]?.let { raw ->
        HomeClockStyle.entries.firstOrNull { it.name == raw }
      } ?: HomeClockStyle.CLASSIC_THIN

    return LauncherPreferences(
      themeMode = themeMode,
      accentColorIndex = accentIndex,
      autoWallpaperTint = this[Keys.AUTO_WALLPAPER_TINT] ?: false,
      wallpaperDominantColorArgb = this[Keys.WALLPAPER_DOMINANT_COLOR_ARGB],
      homeClockStyle = homeClockStyle,
      glassOpacity = (this[Keys.GLASS_OPACITY] ?: 0.72f).coerceIn(0.30f, 0.95f),
      gridColumns = (this[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
      gridRows = (this[Keys.GRID_ROWS] ?: 5).coerceIn(5, 6),
      iconSizeDp = (this[Keys.ICON_SIZE_DP] ?: 52).coerceIn(44, 64),
      iconShape = iconShape,
      selectedIconPackPackage = this[Keys.ICON_PACK_PACKAGE]?.takeIf { it.isNotBlank() },
      showAppLabels = this[Keys.SHOW_APP_LABELS] ?: true,
      dockApps = decodeStringList(this[Keys.DOCK_APPS_JSON]).take(MAX_DOCK_APPS),
      pinnedHomeApps = decodePinnedApps(this[Keys.PINNED_HOME_APPS_JSON]),
      pinnedShortcuts = decodePinnedShortcuts(this[Keys.PINNED_SHORTCUTS_JSON]),
      homeFolders = decodeHomeFolders(this[Keys.HOME_FOLDERS_JSON]),
      homeWidgets = decodeHomeWidgets(this[Keys.HOME_WIDGETS_JSON]),
      showWeatherOnHome = this[Keys.SHOW_WEATHER_ON_HOME] ?: false,
      weatherCityName = this[Keys.WEATHER_CITY_NAME]?.takeIf { it.isNotBlank() } ?: "New Delhi",
      weatherLatitude = this[Keys.WEATHER_LATITUDE] ?: 28.6139,
      weatherLongitude = this[Keys.WEATHER_LONGITUDE] ?: 77.2090,
      swipeUpShortcuts = decodeStringMap(this[Keys.SWIPE_UP_SHORTCUTS_JSON]),
      hiddenApps = this[Keys.HIDDEN_APPS] ?: emptySet(),
      hasVaultPin = !this[Keys.HIDDEN_VAULT_PIN].isNullOrBlank(),
      stickyNotes = decodeStickyNotes(this[Keys.STICKY_NOTES_JSON]),
      doubleTapToLock = this[Keys.DOUBLE_TAP_TO_LOCK] ?: true,
      swipeDownNotification = this[Keys.SWIPE_DOWN_NOTIFICATION] ?: true,
      showStatusBar = this[Keys.SHOW_STATUS_BAR] ?: true,
      enableExpandableDock = this[Keys.ENABLE_EXPANDABLE_DOCK] ?: true,
      drawerColumns = (this[Keys.DRAWER_COLUMNS] ?: 4).coerceIn(4, 5),
      showRecentAppsRow = this[Keys.SHOW_RECENT_APPS_ROW] ?: true,
      wallpaperDimOpacity = (this[Keys.WALLPAPER_DIM_OPACITY] ?: 0.22f).coerceIn(0.0f, 0.80f),
      wallpaperBlurRadiusDp = (this[Keys.WALLPAPER_BLUR_RADIUS_DP] ?: 0f).coerceIn(0f, 20f),
      wallpaperAttribution = this[Keys.WALLPAPER_ATTRIBUTION]?.takeIf { it.isNotBlank() },
      customizationBarActions = decodeCustomizationActions(this[Keys.CUSTOMIZATION_BAR_ACTIONS_JSON]),
      appUsageStats = decodeUsageStats(this[Keys.APP_USAGE_STATS_JSON]),
    )
  }

  suspend fun setThemeMode(mode: LauncherThemeMode) {
    dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setAccentColorIndex(index: Int) {
    val safeIndex = index.coerceIn(0, FluentAccentColor.entries.lastIndex)
    dataStore.edit { it[Keys.ACCENT_COLOR_INDEX] = safeIndex }
  }

  suspend fun setAutoWallpaperTint(enabled: Boolean) {
    dataStore.edit { it[Keys.AUTO_WALLPAPER_TINT] = enabled }
  }

  suspend fun setWallpaperDominantColorArgb(colorArgb: Long?) {
    dataStore.edit { prefs ->
      if (colorArgb == null) {
        prefs.remove(Keys.WALLPAPER_DOMINANT_COLOR_ARGB)
      } else {
        prefs[Keys.WALLPAPER_DOMINANT_COLOR_ARGB] = colorArgb
      }
    }
  }

  suspend fun setHomeClockStyle(style: HomeClockStyle) {
    dataStore.edit { it[Keys.HOME_CLOCK_STYLE] = style.name }
  }

  suspend fun setGlassOpacity(opacity: Float) {
    dataStore.edit { it[Keys.GLASS_OPACITY] = opacity.coerceIn(0.30f, 0.95f) }
  }

  suspend fun setGridColumns(columns: Int) {
    dataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(4, 5) }
  }

  suspend fun setGridRows(rows: Int) {
    dataStore.edit { it[Keys.GRID_ROWS] = rows.coerceIn(5, 6) }
  }

  suspend fun setIconSizeDp(sizeDp: Int) {
    dataStore.edit { it[Keys.ICON_SIZE_DP] = sizeDp.coerceIn(44, 64) }
  }

  suspend fun setIconShape(shape: IconShapeOption) {
    dataStore.edit { it[Keys.ICON_SHAPE] = shape.name }
  }

  suspend fun setSelectedIconPack(packageName: String?) {
    dataStore.edit { prefs ->
      if (packageName.isNullOrBlank()) {
        prefs.remove(Keys.ICON_PACK_PACKAGE)
      } else {
        prefs[Keys.ICON_PACK_PACKAGE] = packageName.trim()
      }
    }
  }

  suspend fun setShowAppLabels(show: Boolean) {
    dataStore.edit { it[Keys.SHOW_APP_LABELS] = show }
  }

  suspend fun setDockApps(packageNames: List<String>) {
    val sanitized = packageNames.distinct().take(MAX_DOCK_APPS)
    dataStore.edit { it[Keys.DOCK_APPS_JSON] = encodeStringList(sanitized) }
  }

  suspend fun setCustomizationBarActions(actions: List<HomeCustomizationAction>) {
    val sanitized = normalizeCustomizationActions(actions)
    dataStore.edit {
      it[Keys.CUSTOMIZATION_BAR_ACTIONS_JSON] = encodeStringList(sanitized.map { item -> item.name })
    }
  }

  suspend fun setPinnedHomeApps(apps: List<PinnedApp>) {
    dataStore.edit { it[Keys.PINNED_HOME_APPS_JSON] = encodePinnedApps(apps) }
  }

  suspend fun pinHomeApp(app: PinnedApp) {
    dataStore.edit { prefs ->
      val current = decodePinnedApps(prefs[Keys.PINNED_HOME_APPS_JSON]).toMutableList()
      current.removeAll {
        it.packageName == app.packageName ||
          (it.page == app.page && it.row == app.row && it.column == app.column)
      }
      current.add(app)
      prefs[Keys.PINNED_HOME_APPS_JSON] = encodePinnedApps(current)
    }
  }

  suspend fun unpinHomeApp(packageName: String) {
    dataStore.edit { prefs ->
      val updated =
        decodePinnedApps(prefs[Keys.PINNED_HOME_APPS_JSON]).filterNot {
          it.packageName == packageName
        }
      prefs[Keys.PINNED_HOME_APPS_JSON] = encodePinnedApps(updated)
    }
  }

  suspend fun setHomeFolders(folders: List<HomeFolder>) {
    dataStore.edit { it[Keys.HOME_FOLDERS_JSON] = encodeHomeFolders(folders) }
  }

  suspend fun pinShortcut(shortcut: PinnedShortcut) {
    dataStore.edit { prefs ->
      val current = decodePinnedShortcuts(prefs[Keys.PINNED_SHORTCUTS_JSON]).toMutableList()
      if (current.none { it.packageName == shortcut.packageName && it.shortcutId == shortcut.shortcutId }) {
        current.add(shortcut)
      }
      prefs[Keys.PINNED_SHORTCUTS_JSON] = encodePinnedShortcuts(current)
    }
  }

  suspend fun unpinShortcut(id: String) {
    dataStore.edit { prefs ->
      val updated = decodePinnedShortcuts(prefs[Keys.PINNED_SHORTCUTS_JSON]).filterNot { it.id == id }
      prefs[Keys.PINNED_SHORTCUTS_JSON] = encodePinnedShortcuts(updated)
    }
  }

  suspend fun addHomeWidget(widget: HomeWidgetRecord) {
    dataStore.edit { prefs ->
      val current = decodeHomeWidgets(prefs[Keys.HOME_WIDGETS_JSON]).toMutableList()
      current.removeAll { it.appWidgetId == widget.appWidgetId }
      current.add(widget)
      prefs[Keys.HOME_WIDGETS_JSON] = encodeHomeWidgets(current)
    }
  }

  suspend fun updateHomeWidgetSize(appWidgetId: Int, sizePreset: WidgetSizePreset) {
    dataStore.edit { prefs ->
      val updated =
        decodeHomeWidgets(prefs[Keys.HOME_WIDGETS_JSON]).map { record ->
          if (record.appWidgetId == appWidgetId) record.copy(sizePreset = sizePreset) else record
        }
      prefs[Keys.HOME_WIDGETS_JSON] = encodeHomeWidgets(updated)
    }
  }

  suspend fun removeHomeWidget(appWidgetId: Int) {
    dataStore.edit { prefs ->
      val updated =
        decodeHomeWidgets(prefs[Keys.HOME_WIDGETS_JSON]).filterNot {
          it.appWidgetId == appWidgetId
        }
      prefs[Keys.HOME_WIDGETS_JSON] = encodeHomeWidgets(updated)
    }
  }

  suspend fun setShowWeatherOnHome(show: Boolean) {
    dataStore.edit { it[Keys.SHOW_WEATHER_ON_HOME] = show }
  }

  suspend fun setWeatherLocation(cityName: String, latitude: Double, longitude: Double) {
    dataStore.edit { prefs ->
      prefs[Keys.WEATHER_CITY_NAME] = cityName.trim().ifBlank { "New Delhi" }
      prefs[Keys.WEATHER_LATITUDE] = latitude
      prefs[Keys.WEATHER_LONGITUDE] = longitude
    }
  }

  suspend fun setSwipeUpShortcut(sourcePackage: String, targetPackage: String?) {
    dataStore.edit { prefs ->
      val map = decodeStringMap(prefs[Keys.SWIPE_UP_SHORTCUTS_JSON]).toMutableMap()
      if (targetPackage.isNullOrBlank()) {
        map.remove(sourcePackage)
      } else {
        map[sourcePackage] = targetPackage
      }
      prefs[Keys.SWIPE_UP_SHORTCUTS_JSON] = encodeStringMap(map)
    }
  }

  suspend fun exportBackupJson(): String {
    val prefs = dataStore.data.first().toLauncherPreferences()
    val root =
      JSONObject()
        .put("schemaVersion", 1)
        .put("app", "Shashwat Launcher")
        .put("developer", "Shashwat Mishra")
        .put("themeMode", prefs.themeMode.name)
        .put("accentColorIndex", prefs.accentColorIndex)
        .put("autoWallpaperTint", prefs.autoWallpaperTint)
        .put("homeClockStyle", prefs.homeClockStyle.name)
        .put("glassOpacity", prefs.glassOpacity.toDouble())
        .put("gridColumns", prefs.gridColumns)
        .put("gridRows", prefs.gridRows)
        .put("iconSizeDp", prefs.iconSizeDp)
        .put("iconShape", prefs.iconShape.name)
        .put("selectedIconPackPackage", prefs.selectedIconPackPackage ?: "")
        .put("showAppLabels", prefs.showAppLabels)
        .put("showStatusBar", prefs.showStatusBar)
        .put("enableExpandableDock", prefs.enableExpandableDock)
        .put("drawerColumns", prefs.drawerColumns)
        .put("showRecentAppsRow", prefs.showRecentAppsRow)
        .put("showWeatherOnHome", prefs.showWeatherOnHome)
        .put("weatherCityName", prefs.weatherCityName)
        .put("weatherLatitude", prefs.weatherLatitude)
        .put("weatherLongitude", prefs.weatherLongitude)
        .put("doubleTapToLock", prefs.doubleTapToLock)
        .put("swipeDownNotification", prefs.swipeDownNotification)
        .put("wallpaperDimOpacity", prefs.wallpaperDimOpacity.toDouble())
        .put("wallpaperBlurRadiusDp", prefs.wallpaperBlurRadiusDp.toDouble())
        .put("dockApps", JSONArray(encodeStringList(prefs.dockApps)))
        .put("pinnedHomeApps", JSONArray(encodePinnedApps(prefs.pinnedHomeApps)))
        .put("pinnedShortcuts", JSONArray(encodePinnedShortcuts(prefs.pinnedShortcuts)))
        .put("homeFolders", JSONArray(encodeHomeFolders(prefs.homeFolders)))
        .put("swipeUpShortcuts", JSONObject(encodeStringMap(prefs.swipeUpShortcuts)))
        .put("hiddenApps", JSONArray(encodeStringList(prefs.hiddenApps.toList())))
        .put("stickyNotes", JSONArray(encodeStickyNotes(prefs.stickyNotes)))
        .put(
          "customizationBarActions",
          JSONArray(encodeStringList(prefs.customizationBarActions.map { it.name })),
        )
    return root.toString(2)
  }

  suspend fun importBackupJson(rawJson: String): Result<Unit> = runCatching {
    val root = JSONObject(rawJson)
    require(root.has("themeMode") || root.has("dockApps") || root.has("pinnedHomeApps")) {
      "Selected file is not a valid Shashwat Launcher backup."
    }
    dataStore.edit { prefs ->
      root.optString("themeMode").takeIf { it.isNotBlank() }?.let { raw ->
        if (LauncherThemeMode.entries.any { it.name == raw }) prefs[Keys.THEME_MODE] = raw
      }
      if (root.has("accentColorIndex")) {
        prefs[Keys.ACCENT_COLOR_INDEX] =
          root.optInt("accentColorIndex", 0).coerceIn(0, FluentAccentColor.entries.lastIndex)
      }
      if (root.has("autoWallpaperTint")) {
        prefs[Keys.AUTO_WALLPAPER_TINT] = root.optBoolean("autoWallpaperTint", false)
      }
      root.optString("homeClockStyle").takeIf { it.isNotBlank() }?.let { raw ->
        if (HomeClockStyle.entries.any { it.name == raw }) prefs[Keys.HOME_CLOCK_STYLE] = raw
      }
      if (root.has("glassOpacity")) {
        prefs[Keys.GLASS_OPACITY] = root.optDouble("glassOpacity", 0.72).toFloat().coerceIn(0.30f, 0.95f)
      }
      if (root.has("gridColumns")) {
        prefs[Keys.GRID_COLUMNS] = root.optInt("gridColumns", 4).coerceIn(4, 5)
      }
      if (root.has("gridRows")) {
        prefs[Keys.GRID_ROWS] = root.optInt("gridRows", 5).coerceIn(5, 6)
      }
      if (root.has("iconSizeDp")) {
        prefs[Keys.ICON_SIZE_DP] = root.optInt("iconSizeDp", 52).coerceIn(44, 64)
      }
      root.optString("iconShape").takeIf { it.isNotBlank() }?.let { raw ->
        if (IconShapeOption.entries.any { it.name == raw }) prefs[Keys.ICON_SHAPE] = raw
      }
      if (root.has("selectedIconPackPackage")) {
        val packPkg = root.optString("selectedIconPackPackage").trim()
        if (packPkg.isBlank()) prefs.remove(Keys.ICON_PACK_PACKAGE)
        else prefs[Keys.ICON_PACK_PACKAGE] = packPkg
      }
      if (root.has("showAppLabels")) prefs[Keys.SHOW_APP_LABELS] = root.optBoolean("showAppLabels", true)
      if (root.has("showStatusBar")) prefs[Keys.SHOW_STATUS_BAR] = root.optBoolean("showStatusBar", true)
      if (root.has("enableExpandableDock")) {
        prefs[Keys.ENABLE_EXPANDABLE_DOCK] = root.optBoolean("enableExpandableDock", true)
      }
      if (root.has("drawerColumns")) {
        prefs[Keys.DRAWER_COLUMNS] = root.optInt("drawerColumns", 4).coerceIn(4, 5)
      }
      if (root.has("showRecentAppsRow")) {
        prefs[Keys.SHOW_RECENT_APPS_ROW] = root.optBoolean("showRecentAppsRow", true)
      }
      if (root.has("showWeatherOnHome")) {
        prefs[Keys.SHOW_WEATHER_ON_HOME] = root.optBoolean("showWeatherOnHome", false)
      }
      root.optString("weatherCityName").takeIf { it.isNotBlank() }?.let { city ->
        prefs[Keys.WEATHER_CITY_NAME] = city
      }
      if (root.has("weatherLatitude") && root.has("weatherLongitude")) {
        prefs[Keys.WEATHER_LATITUDE] = root.optDouble("weatherLatitude", 28.6139)
        prefs[Keys.WEATHER_LONGITUDE] = root.optDouble("weatherLongitude", 77.2090)
      }
      if (root.has("doubleTapToLock")) {
        prefs[Keys.DOUBLE_TAP_TO_LOCK] = root.optBoolean("doubleTapToLock", true)
      }
      if (root.has("swipeDownNotification")) {
        prefs[Keys.SWIPE_DOWN_NOTIFICATION] = root.optBoolean("swipeDownNotification", true)
      }
      if (root.has("wallpaperDimOpacity")) {
        prefs[Keys.WALLPAPER_DIM_OPACITY] =
          root.optDouble("wallpaperDimOpacity", 0.22).toFloat().coerceIn(0f, 0.80f)
      }
      if (root.has("wallpaperBlurRadiusDp")) {
        prefs[Keys.WALLPAPER_BLUR_RADIUS_DP] =
          root.optDouble("wallpaperBlurRadiusDp", 0.0).toFloat().coerceIn(0f, 20f)
      }
      root.optJSONArray("dockApps")?.let { arr ->
        prefs[Keys.DOCK_APPS_JSON] = encodeStringList(decodeStringList(arr.toString()).take(MAX_DOCK_APPS))
      }
      root.optJSONArray("pinnedHomeApps")?.let { arr ->
        prefs[Keys.PINNED_HOME_APPS_JSON] = encodePinnedApps(decodePinnedApps(arr.toString()))
      }
      root.optJSONArray("pinnedShortcuts")?.let { arr ->
        prefs[Keys.PINNED_SHORTCUTS_JSON] = encodePinnedShortcuts(decodePinnedShortcuts(arr.toString()))
      }
      root.optJSONArray("homeFolders")?.let { arr ->
        prefs[Keys.HOME_FOLDERS_JSON] = encodeHomeFolders(decodeHomeFolders(arr.toString()))
      }
      root.optJSONObject("swipeUpShortcuts")?.let { obj ->
        prefs[Keys.SWIPE_UP_SHORTCUTS_JSON] = encodeStringMap(decodeStringMap(obj.toString()))
      }
      root.optJSONArray("hiddenApps")?.let { arr ->
        prefs[Keys.HIDDEN_APPS] = decodeStringList(arr.toString()).toSet()
      }
      root.optJSONArray("stickyNotes")?.let { arr ->
        prefs[Keys.STICKY_NOTES_JSON] = encodeStickyNotes(decodeStickyNotes(arr.toString()))
      }
      root.optJSONArray("customizationBarActions")?.let { arr ->
        val normalized = normalizeCustomizationActions(decodeCustomizationActions(arr.toString()))
        prefs[Keys.CUSTOMIZATION_BAR_ACTIONS_JSON] = encodeStringList(normalized.map { it.name })
      }
    }
  }

  suspend fun hideApp(packageName: String) {
    dataStore.edit { prefs ->
      prefs[Keys.HIDDEN_APPS] = (prefs[Keys.HIDDEN_APPS] ?: emptySet()) + packageName
    }
  }

  suspend fun unhideApp(packageName: String) {
    dataStore.edit { prefs ->
      prefs[Keys.HIDDEN_APPS] = (prefs[Keys.HIDDEN_APPS] ?: emptySet()) - packageName
    }
  }

  suspend fun setVaultPin(pin: String): Boolean {
    if (!isValidPin(pin)) return false
    val hashed = hashPinWithSalt(pin)
    dataStore.edit { it[Keys.HIDDEN_VAULT_PIN] = hashed }
    return true
  }

  suspend fun verifyVaultPin(pin: String): Boolean {
    if (!isValidPin(pin)) return false
    val stored = dataStore.data.first()[Keys.HIDDEN_VAULT_PIN] ?: return false
    val parts = stored.split(':')
    if (parts.size != 2) return false
    val salt = Base64.decode(parts[0], Base64.NO_WRAP)
    val expectedHash = parts[1]
    val candidateHash = sha256Base64(salt, pin)
    return MessageDigest.isEqual(
      expectedHash.toByteArray(Charsets.UTF_8),
      candidateHash.toByteArray(Charsets.UTF_8),
    )
  }

  suspend fun clearVaultPin() {
    dataStore.edit { it.remove(Keys.HIDDEN_VAULT_PIN) }
  }

  suspend fun addStickyNote(text: String, colorHex: Long = DEFAULT_NOTE_COLOR): StickyNote {
    val note =
      StickyNote(
        id = UUID.randomUUID().toString(),
        text = text.trim(),
        colorHex = colorHex,
      )
    dataStore.edit { prefs ->
      val current = decodeStickyNotes(prefs[Keys.STICKY_NOTES_JSON]).toMutableList()
      current.add(0, note)
      prefs[Keys.STICKY_NOTES_JSON] = encodeStickyNotes(current)
    }
    return note
  }

  suspend fun updateStickyNote(note: StickyNote) {
    dataStore.edit { prefs ->
      val updated =
        decodeStickyNotes(prefs[Keys.STICKY_NOTES_JSON]).map { existing ->
          if (existing.id == note.id) note else existing
        }
      prefs[Keys.STICKY_NOTES_JSON] = encodeStickyNotes(updated)
    }
  }

  suspend fun deleteStickyNote(noteId: String) {
    dataStore.edit { prefs ->
      val updated =
        decodeStickyNotes(prefs[Keys.STICKY_NOTES_JSON]).filterNot { it.id == noteId }
      prefs[Keys.STICKY_NOTES_JSON] = encodeStickyNotes(updated)
    }
  }

  suspend fun setDoubleTapToLock(enabled: Boolean) {
    dataStore.edit { it[Keys.DOUBLE_TAP_TO_LOCK] = enabled }
  }

  suspend fun setSwipeDownNotification(enabled: Boolean) {
    dataStore.edit { it[Keys.SWIPE_DOWN_NOTIFICATION] = enabled }
  }

  suspend fun setShowStatusBar(show: Boolean) {
    dataStore.edit { it[Keys.SHOW_STATUS_BAR] = show }
  }

  suspend fun setEnableExpandableDock(enabled: Boolean) {
    dataStore.edit { it[Keys.ENABLE_EXPANDABLE_DOCK] = enabled }
  }

  suspend fun setDrawerColumns(columns: Int) {
    dataStore.edit { it[Keys.DRAWER_COLUMNS] = columns.coerceIn(4, 5) }
  }

  suspend fun setShowRecentAppsRow(show: Boolean) {
    dataStore.edit { it[Keys.SHOW_RECENT_APPS_ROW] = show }
  }

  suspend fun setWallpaperDimOpacity(dimOpacity: Float) {
    dataStore.edit { it[Keys.WALLPAPER_DIM_OPACITY] = dimOpacity.coerceIn(0.0f, 0.80f) }
  }

  suspend fun setWallpaperBlurRadiusDp(blurDp: Float) {
    dataStore.edit { it[Keys.WALLPAPER_BLUR_RADIUS_DP] = blurDp.coerceIn(0f, 20f) }
  }

  suspend fun setWallpaperAttribution(attribution: String?) {
    dataStore.edit { prefs ->
      if (attribution.isNullOrBlank()) {
        prefs.remove(Keys.WALLPAPER_ATTRIBUTION)
      } else {
        prefs[Keys.WALLPAPER_ATTRIBUTION] = attribution
      }
    }
  }

  suspend fun recordAppLaunch(packageName: String) {
    val now = System.currentTimeMillis()
    dataStore.edit { prefs ->
      val stats = decodeUsageStats(prefs[Keys.APP_USAGE_STATS_JSON]).toMutableMap()
      val previous = stats[packageName] ?: AppUsageStat()
      stats[packageName] =
        AppUsageStat(
          launchCount = previous.launchCount + 1,
          lastOpenedMillis = now,
        )
      prefs[Keys.APP_USAGE_STATS_JSON] = encodeUsageStats(stats)
    }
  }

  private fun isValidPin(pin: String): Boolean =
    pin.length == 4 && pin.all { it.isDigit() }

  private fun hashPinWithSalt(pin: String): String {
    val salt = ByteArray(16)
    SecureRandom().nextBytes(salt)
    val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
    val hashB64 = sha256Base64(salt, pin)
    return "$saltB64:$hashB64"
  }

  private fun sha256Base64(salt: ByteArray, pin: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update(salt)
    digest.update(pin.toByteArray(Charsets.UTF_8))
    return Base64.encodeToString(digest.digest(), Base64.NO_WRAP)
  }

  private fun encodeStringList(items: List<String>): String {
    val array = JSONArray()
    items.forEach { array.put(it) }
    return array.toString()
  }

  private fun decodeStringList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val value = array.optString(i)
          if (value.isNotBlank()) add(value)
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun decodeCustomizationActions(raw: String?): List<HomeCustomizationAction> {
    val parsed =
      decodeStringList(raw).mapNotNull { name ->
        HomeCustomizationAction.entries.firstOrNull { it.name == name }
      }
    return normalizeCustomizationActions(parsed)
  }

  private fun normalizeCustomizationActions(
    actions: List<HomeCustomizationAction>,
  ): List<HomeCustomizationAction> {
    val distinct = actions.distinct().toMutableList()
    for (fallback in HomeCustomizationAction.DEFAULT_BAR_ACTIONS + HomeCustomizationAction.entries) {
      if (distinct.size >= HomeCustomizationAction.SLOT_COUNT) break
      if (fallback !in distinct) {
        distinct.add(fallback)
      }
    }
    return distinct.take(HomeCustomizationAction.SLOT_COUNT)
  }

  private fun encodePinnedApps(apps: List<PinnedApp>): String {
    val array = JSONArray()
    apps.forEach { app ->
      array.put(
        JSONObject()
          .put("packageName", app.packageName)
          .put("page", app.page)
          .put("row", app.row)
          .put("column", app.column)
      )
    }
    return array.toString()
  }

  private fun decodePinnedApps(raw: String?): List<PinnedApp> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val pkg = obj.optString("packageName")
          if (pkg.isBlank()) continue
          add(
            PinnedApp(
              packageName = pkg,
              page = obj.optInt("page", 0),
              row = obj.optInt("row", 0),
              column = obj.optInt("column", 0),
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun encodeStickyNotes(notes: List<StickyNote>): String {
    val array = JSONArray()
    notes.forEach { note ->
      array.put(
        JSONObject()
          .put("id", note.id)
          .put("text", note.text)
          .put("colorHex", note.colorHex)
      )
    }
    return array.toString()
  }

  private fun decodeStickyNotes(raw: String?): List<StickyNote> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val id = obj.optString("id")
          if (id.isBlank()) continue
          add(
            StickyNote(
              id = id,
              text = obj.optString("text"),
              colorHex = obj.optLong("colorHex", DEFAULT_NOTE_COLOR),
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun encodeUsageStats(stats: Map<String, AppUsageStat>): String {
    val root = JSONObject()
    stats.forEach { (pkg, stat) ->
      root.put(
        pkg,
        JSONObject()
          .put("c", stat.launchCount)
          .put("t", stat.lastOpenedMillis),
      )
    }
    return root.toString()
  }

  private fun decodeUsageStats(raw: String?): Map<String, AppUsageStat> {
    if (raw.isNullOrBlank()) return emptyMap()
    return try {
      val root = JSONObject(raw)
      val keys = root.keys()
      buildMap {
        while (keys.hasNext()) {
          val pkg = keys.next()
          val obj = root.optJSONObject(pkg) ?: continue
          put(
            pkg,
            AppUsageStat(
              launchCount = obj.optInt("c", 0),
              lastOpenedMillis = obj.optLong("t", 0L),
            ),
          )
        }
      }
    } catch (_: Exception) {
      emptyMap()
    }
  }

  private fun encodeHomeFolders(folders: List<HomeFolder>): String {
    val array = JSONArray()
    folders.forEach { folder ->
      array.put(
        JSONObject()
          .put("id", folder.id)
          .put("title", folder.title)
          .put("appPackages", JSONArray(encodeStringList(folder.appPackages)))
          .put("page", folder.page)
          .put("row", folder.row)
          .put("column", folder.column)
      )
    }
    return array.toString()
  }

  private fun decodeHomeFolders(raw: String?): List<HomeFolder> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val id = obj.optString("id")
          if (id.isBlank()) continue
          val pkgs = decodeStringList(obj.optJSONArray("appPackages")?.toString())
          if (pkgs.isEmpty()) continue
          add(
            HomeFolder(
              id = id,
              title = obj.optString("title").ifBlank { "Folder" },
              appPackages = pkgs,
              page = obj.optInt("page", 0),
              row = obj.optInt("row", 0),
              column = obj.optInt("column", 0),
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun encodePinnedShortcuts(shortcuts: List<PinnedShortcut>): String {
    val array = JSONArray()
    shortcuts.forEach { s ->
      array.put(
        JSONObject()
          .put("id", s.id)
          .put("packageName", s.packageName)
          .put("shortcutId", s.shortcutId)
          .put("label", s.label)
          .put("page", s.page)
          .put("row", s.row)
          .put("column", s.column)
      )
    }
    return array.toString()
  }

  private fun decodePinnedShortcuts(raw: String?): List<PinnedShortcut> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val id = obj.optString("id")
          val pkg = obj.optString("packageName")
          val shortcutId = obj.optString("shortcutId")
          if (id.isBlank() || pkg.isBlank() || shortcutId.isBlank()) continue
          add(
            PinnedShortcut(
              id = id,
              packageName = pkg,
              shortcutId = shortcutId,
              label = obj.optString("label").ifBlank { "Shortcut" },
              page = obj.optInt("page", 0),
              row = obj.optInt("row", 0),
              column = obj.optInt("column", 0),
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun encodeHomeWidgets(widgets: List<HomeWidgetRecord>): String {
    val array = JSONArray()
    widgets.forEach { w ->
      array.put(
        JSONObject()
          .put("appWidgetId", w.appWidgetId)
          .put("providerPackage", w.providerPackage)
          .put("providerClass", w.providerClass)
          .put("sizePreset", w.sizePreset.name)
      )
    }
    return array.toString()
  }

  private fun decodeHomeWidgets(raw: String?): List<HomeWidgetRecord> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val widgetId = obj.optInt("appWidgetId", -1)
          val pkg = obj.optString("providerPackage")
          val cls = obj.optString("providerClass")
          if (widgetId < 0 || pkg.isBlank() || cls.isBlank()) continue
          val sizeRaw = obj.optString("sizePreset")
          val size =
            WidgetSizePreset.entries.firstOrNull { it.name == sizeRaw } ?: WidgetSizePreset.MEDIUM
          add(
            HomeWidgetRecord(
              appWidgetId = widgetId,
              providerPackage = pkg,
              providerClass = cls,
              sizePreset = size,
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun encodeStringMap(map: Map<String, String>): String {
    val obj = JSONObject()
    map.forEach { (k, v) -> obj.put(k, v) }
    return obj.toString()
  }

  private fun decodeStringMap(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    return try {
      val obj = JSONObject(raw)
      val keys = obj.keys()
      buildMap {
        while (keys.hasNext()) {
          val k = keys.next()
          val v = obj.optString(k)
          if (k.isNotBlank() && v.isNotBlank()) put(k, v)
        }
      }
    } catch (_: Exception) {
      emptyMap()
    }
  }

  companion object {
    const val MAX_DOCK_APPS = 10
    const val DEFAULT_NOTE_COLOR = 0xFFFFF475L
  }
}
