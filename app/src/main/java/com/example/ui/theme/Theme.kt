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
  val topSheen: Color,
  val primaryText: Color,
  val secondaryText: Color,
  val divider: Color,
  val textShadow: Shadow?,
  val iconLabelShadow: Shadow,
  val accentColor: Color,
  val isLight: Boolean,
)

private val DefaultLightAcrylicColors =
  FluentAcrylicColors(
    mode = LauncherThemeMode.LIGHT,
    accent = FluentAccentColor.AZURE,
    surface = FluentLightAcrylic,
    elevatedSurface = Color(0xEBFFFFFF),
    hairlineBorder = FluentLightHairlineBorder,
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
    topSheen = FluentDarkSheen,
    primaryText = FluentDarkPrimaryText,
    secondaryText = FluentDarkSecondaryText,
    divider = FluentSurfaceDividerDark,
    textShadow = null,
    iconLabelShadow = FluentTextShadow,
    accentColor = FluentAzureLight,
    isLight = false,
  )

private fun buildAcrylicColors(
  themeMode: LauncherThemeMode,
  accentColor: FluentAccentColor,
): FluentAcrylicColors {
  return when (themeMode) {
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
  content: @Composable () -> Unit,
) {
  val acrylicColors = buildAcrylicColors(themeMode, accentColor)
  val colorScheme =
    when (themeMode) {
      LauncherThemeMode.LIGHT ->
        lightColorScheme(
          primary = accentColor.primary,
          onPrimary = Color.White,
          primaryContainer = accentColor.primary.copy(alpha = 0.14f),
          onPrimaryContainer = accentColor.primary,
          secondary = accentColor.darkVariant,
          onSecondary = FluentLightPrimaryText,
          background = Color.Transparent,
          onBackground = FluentLightPrimaryText,
          surface = FluentLightAcrylic,
          onSurface = FluentLightPrimaryText,
          surfaceVariant = FluentLightContainer,
          onSurfaceVariant = FluentLightSecondaryText,
          outline = FluentLightHairlineBorder,
        )

      LauncherThemeMode.DARK ->
        darkColorScheme(
          primary = accentColor.darkVariant,
          onPrimary = Color(0xFF0A141E),
          primaryContainer = accentColor.primary.copy(alpha = 0.28f),
          onPrimaryContainer = Color.White,
          secondary = accentColor.primary,
          onSecondary = Color.White,
          background = Color.Transparent,
          onBackground = FluentDarkPrimaryText,
          surface = FluentDarkAcrylic,
          onSurface = FluentDarkPrimaryText,
          surfaceVariant = FluentDarkContainer,
          onSurfaceVariant = FluentDarkSecondaryText,
          outline = FluentDarkHairlineBorder,
        )

      LauncherThemeMode.TRANSPARENT ->
        darkColorScheme(
          primary = accentColor.darkVariant,
          onPrimary = Color(0xFF0A141E),
          primaryContainer = accentColor.primary.copy(alpha = 0.36f),
          onPrimaryContainer = Color.White,
          secondary = accentColor.primary,
          onSecondary = Color.White,
          background = Color.Transparent,
          onBackground = FluentTransparentPrimaryText,
          surface = FluentTransparentAcrylic,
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
