package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

/**
 * Runtime-switchable Fluent surface modes matching Microsoft Launcher.
 */
enum class LauncherThemeMode(val displayName: String) {
  LIGHT("Light"),
  DARK("Dark"),
  TRANSPARENT("Transparent"),
}

/**
 * Microsoft Fluent accent color palette switchable at runtime.
 */
enum class FluentAccentColor(
  val displayName: String,
  val primary: Color,
  val darkVariant: Color,
) {
  AZURE("Azure", FluentAzure, FluentAzureLight),
  CYAN("Fluent Cyan", FluentCyan, FluentCyanLight),
  EMERALD("Emerald", FluentEmerald, FluentEmeraldLight),
  ROYAL_PURPLE("Royal Purple", FluentRoyalPurple, FluentRoyalPurpleLight),
  SUNSET_ORANGE("Sunset Orange", FluentSunsetOrange, FluentSunsetOrangeLight),
}

@Immutable
data class FluentAcrylicColors(
  val mode: LauncherThemeMode,
  val accent: FluentAccentColor,
  val surface: Color,
  val elevatedSurface: Color,
  val hairlineBorder: Color,
  val specularBorderTop: Color,
  val specularBorderBottom: Color,
  val topSheen: Color,
  val primaryText: Color,
  val secondaryText: Color,
  val divider: Color,
  val textShadow: Shadow?,
  val iconLabelShadow: Shadow,
  val accentColor: Color,
  val isLight: Boolean,
  val isWallpaperTinted: Boolean = false,
)

private val DefaultLightAcrylicColors =
  FluentAcrylicColors(
    mode = LauncherThemeMode.LIGHT,
    accent = FluentAccentColor.AZURE,
    surface = FluentLightAcrylic,
    elevatedSurface = Color(0xEBFFFFFF),
    hairlineBorder = FluentLightHairlineBorder,
    specularBorderTop = Color.White.copy(alpha = 0.72f),
    specularBorderBottom = Color.Black.copy(alpha = 0.11f),
    topSheen = FluentLightSheen,
    primaryText = FluentLightPrimaryText,
    secondaryText = FluentLightSecondaryText,
    divider = FluentSurfaceDividerLight,
    textShadow = null,
    iconLabelShadow = FluentTextShadow,
    accentColor = FluentAzure,
    isLight = true,
  )

private val DefaultDarkAcrylicColors =
  FluentAcrylicColors(
    mode = LauncherThemeMode.DARK,
    accent = FluentAccentColor.AZURE,
    surface = FluentDarkAcrylic,
    elevatedSurface = Color(0xEB262626),
    hairlineBorder = FluentDarkHairlineBorder,
    specularBorderTop = Color.White.copy(alpha = 0.35f),
    specularBorderBottom = Color.White.copy(alpha = 0.05f),
    topSheen = FluentDarkSheen,
    primaryText = FluentDarkPrimaryText,
    secondaryText = FluentDarkSecondaryText,
    divider = FluentSurfaceDividerDark,
    textShadow = null,
    iconLabelShadow = FluentTextShadow,
    accentColor = FluentAzureLight,
    isLight = false,
  )

private fun harmonizeAccentForMode(seed: Color, isLight: Boolean): Color {
  val hsv = FloatArray(3)
  android.graphics.Color.colorToHSV(seed.toArgb(), hsv)
  // Keep hue intact while ensuring crisp readability on both dark and light Acrylic glass
  hsv[1] = hsv[1].coerceIn(0.32f, 0.78f)
  hsv[2] = if (isLight) hsv[2].coerceIn(0.38f, 0.62f) else hsv[2].coerceIn(0.76f, 0.96f)
  return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun buildAcrylicColors(
  themeMode: LauncherThemeMode,
  accentColor: FluentAccentColor,
  autoWallpaperTint: Boolean,
  wallpaperSeedColor: Color?,
): FluentAcrylicColors {
  val base =
    when (themeMode) {
      LauncherThemeMode.LIGHT ->
        DefaultLightAcrylicColors.copy(
          accent = accentColor,
          accentColor = accentColor.primary,
        )

      LauncherThemeMode.DARK ->
        DefaultDarkAcrylicColors.copy(
          accent = accentColor,
          accentColor = accentColor.darkVariant,
        )

      LauncherThemeMode.TRANSPARENT ->
        FluentAcrylicColors(
          mode = LauncherThemeMode.TRANSPARENT,
          accent = accentColor,
          surface = FluentTransparentAcrylic,
          elevatedSurface = Color(0x73000000),
          hairlineBorder = FluentTransparentHairlineBorder,
          specularBorderTop = Color.White.copy(alpha = 0.35f),
          specularBorderBottom = Color.White.copy(alpha = 0.05f),
          topSheen = FluentTransparentSheen,
          primaryText = FluentTransparentPrimaryText,
          secondaryText = FluentTransparentSecondaryText,
          divider = FluentSurfaceDividerDark,
          textShadow = FluentTextShadow,
          iconLabelShadow = FluentTextShadow,
          accentColor = accentColor.darkVariant,
          isLight = false,
        )
    }

  if (!autoWallpaperTint || wallpaperSeedColor == null) return base

  val harmonizedAccent = harmonizeAccentForMode(wallpaperSeedColor, base.isLight)
  val tintedSurface =
    if (base.isLight) {
      lerp(base.surface, wallpaperSeedColor.copy(alpha = base.surface.alpha), 0.11f)
    } else {
      lerp(base.surface, wallpaperSeedColor.copy(alpha = base.surface.alpha), 0.15f)
    }
  val tintedElevated =
    if (base.isLight) {
      lerp(base.elevatedSurface, wallpaperSeedColor.copy(alpha = base.elevatedSurface.alpha), 0.09f)
    } else {
      lerp(base.elevatedSurface, wallpaperSeedColor.copy(alpha = base.elevatedSurface.alpha), 0.14f)
    }
  val tintedRimTop =
    if (base.isLight) {
      lerp(Color.White.copy(alpha = 0.72f), harmonizedAccent.copy(alpha = 0.48f), 0.32f)
    } else {
      lerp(Color.White.copy(alpha = 0.35f), harmonizedAccent.copy(alpha = 0.42f), 0.36f)
    }
  val tintedRimBottom =
    if (base.isLight) {
      lerp(Color.Black.copy(alpha = 0.10f), harmonizedAccent.copy(alpha = 0.14f), 0.30f)
    } else {
      lerp(Color.White.copy(alpha = 0.05f), harmonizedAccent.copy(alpha = 0.10f), 0.30f)
    }

  return base.copy(
    surface = tintedSurface,
    elevatedSurface = tintedElevated,
    specularBorderTop = tintedRimTop,
    specularBorderBottom = tintedRimBottom,
    accentColor = harmonizedAccent,
    isWallpaperTinted = true,
  )
}

val FluentShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

val LocalFluentAcrylicColors = staticCompositionLocalOf { DefaultDarkAcrylicColors }

object FluentTheme {
  val acrylic: FluentAcrylicColors
    @Composable @ReadOnlyComposable get() = LocalFluentAcrylicColors.current
}

@Composable
fun ShashwatLauncherTheme(
  themeMode: LauncherThemeMode = LauncherThemeMode.DARK,
  accentColor: FluentAccentColor = FluentAccentColor.AZURE,
  autoWallpaperTint: Boolean = false,
  wallpaperSeedColor: Color? = null,
  content: @Composable () -> Unit,
) {
  val acrylicColors =
    buildAcrylicColors(themeMode, accentColor, autoWallpaperTint, wallpaperSeedColor)
  val effectivePrimary =
    if (acrylicColors.isWallpaperTinted) acrylicColors.accentColor else accentColor.primary
  val effectiveDarkPrimary =
    if (acrylicColors.isWallpaperTinted) acrylicColors.accentColor else accentColor.darkVariant

  val colorScheme =
    when (themeMode) {
      LauncherThemeMode.LIGHT ->
        lightColorScheme(
          primary = effectivePrimary,
          onPrimary = Color.White,
          primaryContainer = effectivePrimary.copy(alpha = 0.14f),
          onPrimaryContainer = effectivePrimary,
          secondary = effectiveDarkPrimary,
          onSecondary = FluentLightPrimaryText,
          background = Color.Transparent,
          onBackground = FluentLightPrimaryText,
          surface = acrylicColors.surface,
          onSurface = FluentLightPrimaryText,
          surfaceVariant = FluentLightContainer,
          onSurfaceVariant = FluentLightSecondaryText,
          outline = FluentLightHairlineBorder,
        )

      LauncherThemeMode.DARK ->
        darkColorScheme(
          primary = effectiveDarkPrimary,
          onPrimary = Color(0xFF0A141E),
          primaryContainer = effectiveDarkPrimary.copy(alpha = 0.28f),
          onPrimaryContainer = Color.White,
          secondary = effectivePrimary,
          onSecondary = Color.White,
          background = Color.Transparent,
          onBackground = FluentDarkPrimaryText,
          surface = acrylicColors.surface,
          onSurface = FluentDarkPrimaryText,
          surfaceVariant = FluentDarkContainer,
          onSurfaceVariant = FluentDarkSecondaryText,
          outline = FluentDarkHairlineBorder,
        )

      LauncherThemeMode.TRANSPARENT ->
        darkColorScheme(
          primary = effectiveDarkPrimary,
          onPrimary = Color(0xFF0A141E),
          primaryContainer = effectiveDarkPrimary.copy(alpha = 0.36f),
          onPrimaryContainer = Color.White,
          secondary = effectivePrimary,
          onSecondary = Color.White,
          background = Color.Transparent,
          onBackground = FluentTransparentPrimaryText,
          surface = acrylicColors.surface,
          onSurface = FluentTransparentPrimaryText,
          surfaceVariant = Color(0x40000000),
          onSurfaceVariant = FluentTransparentSecondaryText,
          outline = FluentTransparentHairlineBorder,
        )
    }

  CompositionLocalProvider(LocalFluentAcrylicColors provides acrylicColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = FluentShapes,
      content = content,
    )
  }
}

/**
 * Compatibility wrapper forwarding to ShashwatLauncherTheme.
 */
@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val mode = if (darkTheme) LauncherThemeMode.DARK else LauncherThemeMode.LIGHT
  ShashwatLauncherTheme(
    themeMode = mode,
    accentColor = FluentAccentColor.AZURE,
    content = content,
  )
}
