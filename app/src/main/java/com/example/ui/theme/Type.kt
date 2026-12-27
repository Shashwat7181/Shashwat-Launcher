package com.example.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Lightweight humanist sans-serif-light family resolved directly from Android system fonts
 * to keep APK footprint and RAM overhead minimal on low-memory devices.
 */
val FluentClockFontFamily: FontFamily =
  FontFamily(Typeface.create("sans-serif-light", Typeface.NORMAL))

val FluentUiFontFamily: FontFamily = FontFamily.SansSerif

val FluentTextShadow =
  Shadow(
    color = FluentLabelShadowColor,
    offset = Offset(0f, 2f),
    blurRadius = 4f,
  )

val FluentClockShadow =
  Shadow(
    color = Color.Black.copy(alpha = 0.45f),
    offset = Offset(0f, 3f),
    blurRadius = 10f,
  )

val HomeClockTextStyle =
  TextStyle(
    fontFamily = FluentClockFontFamily,
    fontWeight = FontWeight.Light,
    fontSize = 56.sp,
    lineHeight = 62.sp,
    letterSpacing = (-1.5).sp,
    fontFeatureSettings = "tnum",
    shadow = FluentClockShadow,
  )

val HomeDateTextStyle =
  TextStyle(
    fontFamily = FluentUiFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.15.sp,
    shadow = FluentTextShadow,
  )

val AppIconLabelStyle =
  TextStyle(
    fontFamily = FluentUiFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 15.sp,
    letterSpacing = 0.1.sp,
    shadow = FluentTextShadow,
  )

val AppTypography =
  Typography(
    displayLarge = HomeClockTextStyle,
    headlineMedium =
      TextStyle(
        fontFamily = FluentUiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.25).sp,
      ),
    titleLarge =
      TextStyle(
        fontFamily = FluentUiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp,
      ),
    titleMedium =
      TextStyle(
        fontFamily = FluentUiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp,
      ),
    titleSmall =
      TextStyle(
        fontFamily = FluentUiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
      ),
    bodyLarge =
      TextStyle(
        fontFamily = FluentUiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp,
      ),
    bodyMedium =
      TextStyle(
        fontFamily = FluentUiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
      ),
    labelLarge =
      TextStyle(
        fontFamily = FluentUiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
      ),
    labelMedium = AppIconLabelStyle,
    labelSmall =
      TextStyle(
        fontFamily = FluentUiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
      ),
  )

// Alias preserved for compatibility with starter references.
val Typography = AppTypography
