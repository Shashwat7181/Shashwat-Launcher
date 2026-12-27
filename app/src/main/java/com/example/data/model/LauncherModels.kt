package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.IconShapeOption
import com.example.ui.theme.FluentAccentColor
import com.example.ui.theme.LauncherThemeMode

enum class AppCategory(val displayName: String) {
  ALL("All"),
  SOCIAL("Social"),
  STUDY_TOOLS("Study & Tools"),
  MEDIA("Media"),
  SYSTEM("System"),
}

enum class HomeClockStyle(val displayName: String) {
  CLASSIC_THIN("Classic Thin"),
  MODERN_BOLD_STACK("Bold Stack"),
  MINIMAL_ANALOG_DIGITAL("Analog + Digital"),
}

enum class HomeCustomizationAction(
  val label: String,
  val description: String,
) {
  WALLPAPER("Wallpaper", "Gallery & wallpaper appearance"),
  THEMES("Themes", "Fluent glass mode & accent color"),
  WIDGETS("Widgets", "Home widgets & live weather card"),
  HIDDEN("Hidden", "PIN-locked Hidden Apps Vault"),
  SETTINGS("Settings", "Full launcher preferences"),
  BING_WALLPAPER("Daily Bing", "Apply today's Bing daily photo"),
  APP_DRAWER("All Apps", "Open the full App Drawer"),
  SEARCH("Search", "Search apps & contacts instantly"),
  SLEEP_AOD("Sleep", "Enter pure-black OLED Always-On display"),
  TORCH("Torch", "Toggle camera flashlight quickly"),
  HOME_LAYOUT("Layout", "Grid size, clock style & icon shape"),
  DOCK_SETTINGS("Dock", "Customize dock rows & quick toggles"),
  GESTURES("Gestures", "Configure swipe & double-tap actions");

  companion object {
    const val SLOT_COUNT = 5
    val DEFAULT_BAR_ACTIONS: List<HomeCustomizationAction> =
      listOf(WALLPAPER, THEMES, WIDGETS, HIDDEN, SETTINGS)
  }
}

@Immutable
data class WallpaperState(
  val filePath: String? = null,
  val versionTimestamp: Long = 0L,
  val dimOpacity: Float = 0.22f,
  val blurRadius: Dp = 0.dp,
  val isLoading: Boolean = false,
  val attribution: String? = null,
  val errorMessage: String? = null,
  val dominantColorArgb: Long? = null,
) {
  val hasCustomWallpaper: Boolean
    get() = !filePath.isNullOrBlank()
}

@Immutable
data class AppInfo(
  val packageName: String,
  val activityName: String,
  val label: String,
  val icon: ImageBitmap? = null,
  val edgeColorArgb: Long? = null,
  val isLegacyIcon: Boolean = false,
  val hasIconPackOverride: Boolean = false,
  val isSystemApp: Boolean = false,
  val category: AppCategory = AppCategory.STUDY_TOOLS,
  val launchCount: Int = 0,
  val lastOpenedMillis: Long = 0L,
) {
  val uniqueKey: String
    get() = "$packageName/$activityName"
}

@Immutable
data class AppShortcutItem(
  val packageName: String,
  val shortcutId: String,
  val label: String,
  val icon: ImageBitmap? = null,
)

@Immutable
data class PinnedShortcut(
  val id: String,
  val packageName: String,
  val shortcutId: String,
  val label: String,
  val page: Int = 0,
  val row: Int = 0,
  val column: Int = 0,
)

@Immutable
data class HomeFolder(
  val id: String,
  val title: String,
  val appPackages: List<String> = emptyList(),
  val page: Int = 0,
  val row: Int = 0,
  val column: Int = 0,
)

@Immutable
data class PinnedApp(
  val packageName: String,
  val page: Int = 0,
  val row: Int = 0,
  val column: Int = 0,
)

@Immutable
data class StickyNote(
  val id: String,
  val text: String,
  val colorHex: Long = 0xFFFFF475L,
)

@Immutable
data class AppUsageStat(
  val launchCount: Int = 0,
  val lastOpenedMillis: Long = 0L,
)

enum class WidgetSizePreset(val displayName: String, val heightDp: Int) {
  SMALL("Small", 110),
  MEDIUM("Medium", 180),
  TALL("Tall", 280),
}

@Immutable
data class HomeWidgetRecord(
  val appWidgetId: Int,
  val providerPackage: String,
  val providerClass: String,
  val sizePreset: WidgetSizePreset = WidgetSizePreset.MEDIUM,
)

@Immutable
data class WeatherData(
  val cityName: String,
  val region: String = "",
  val temperatureC: Double,
  val apparentTempC: Double,
  val humidityPercent: Int,
  val windSpeedKmh: Double,
  val weatherCode: Int,
  val conditionLabel: String,
  val isDay: Boolean,
  val highC: Double,
  val lowC: Double,
  val updatedAtMillis: Long,
)

@Immutable
data class WeatherCityResult(
  val name: String,
  val region: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
) {
  val displaySubtitle: String
    get() = listOf(region, country).filter { it.isNotBlank() }.joinToString(", ")
}

@Immutable
data class WeatherState(
  val data: WeatherData? = null,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val cityResults: List<WeatherCityResult> = emptyList(),
  val isSearchingCities: Boolean = false,
)

@Immutable
data class LauncherPreferences(
  val themeMode: LauncherThemeMode = LauncherThemeMode.TRANSPARENT,
  val accentColorIndex: Int = 0,
  val autoWallpaperTint: Boolean = false,
  val wallpaperDominantColorArgb: Long? = null,
  val homeClockStyle: HomeClockStyle = HomeClockStyle.CLASSIC_THIN,
  val glassOpacity: Float = 0.72f,
  val gridColumns: Int = 4,
  val gridRows: Int = 5,
  val iconSizeDp: Int = 52,
  val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
  val selectedIconPackPackage: String? = null,
  val showAppLabels: Boolean = true,
  val dockApps: List<String> = emptyList(),
  val pinnedHomeApps: List<PinnedApp> = emptyList(),
  val pinnedShortcuts: List<PinnedShortcut> = emptyList(),
  val homeFolders: List<HomeFolder> = emptyList(),
  val homeWidgets: List<HomeWidgetRecord> = emptyList(),
  val showWeatherOnHome: Boolean = false,
  val weatherCityName: String = "New Delhi",
  val weatherLatitude: Double = 28.6139,
  val weatherLongitude: Double = 77.2090,
  val swipeUpShortcuts: Map<String, String> = emptyMap(),
  val hiddenApps: Set<String> = emptySet(),
  val hasVaultPin: Boolean = false,
  val stickyNotes: List<StickyNote> = emptyList(),
  val doubleTapToLock: Boolean = true,
  val swipeDownNotification: Boolean = true,
  val showStatusBar: Boolean = true,
  val enableExpandableDock: Boolean = true,
  val drawerColumns: Int = 4,
  val showRecentAppsRow: Boolean = true,
  val wallpaperDimOpacity: Float = 0.22f,
  val wallpaperBlurRadiusDp: Float = 0f,
  val wallpaperAttribution: String? = null,
  val customizationBarActions: List<HomeCustomizationAction> = HomeCustomizationAction.DEFAULT_BAR_ACTIONS,
  val appUsageStats: Map<String, AppUsageStat> = emptyMap(),
) {
  val accentColor: FluentAccentColor
    get() = FluentAccentColor.entries.getOrElse(accentColorIndex) { FluentAccentColor.AZURE }
}
