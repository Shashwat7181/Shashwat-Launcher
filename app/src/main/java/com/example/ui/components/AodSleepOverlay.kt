package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.ui.theme.OutfitClockFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Pure-black OLED Always-On Display (AOD) sleep mode overlay used in place of
 * Accessibility-based screen lock so the APK stays Play Protect compliant.
 *
 * Softly dims window brightness while visible, hides system bars, shifts the clock
 * subtly every 30 seconds to reduce OLED burn-in, and wakes on double-tap or Back.
 */
@Composable
fun AodSleepOverlay(
  batteryPercent: Int,
  isCharging: Boolean,
  restoreStatusBar: Boolean,
  onWake: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val activity = remember(context) { context.findActivity() }

  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var shiftStep by remember { mutableIntStateOf(0) }
  var hintHighlighted by remember { mutableStateOf(true) }
  var dragAccum by remember { mutableFloatStateOf(0f) }

  // Dim window brightness & hide system bars while in AOD sleep mode, restoring on exit
  DisposableEffect(activity, restoreStatusBar) {
    val window = activity?.window
    val prevBrightness = window?.attributes?.screenBrightness ?: -1f
    if (window != null) {
      val params = window.attributes
      params.screenBrightness = 0.02f
      window.attributes = params
      val controller = WindowInsetsControllerCompat(window, window.decorView)
      controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller.hide(WindowInsetsCompat.Type.systemBars())
    }
    onDispose {
      if (window != null) {
        val params = window.attributes
        params.screenBrightness = prevBrightness
        window.attributes = params
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.show(WindowInsetsCompat.Type.navigationBars())
        if (restoreStatusBar) {
          controller.show(WindowInsetsCompat.Type.statusBars())
        } else {
          controller.hide(WindowInsetsCompat.Type.statusBars())
        }
      }
    }
  }

  LaunchedEffect(Unit) {
    var tick = 0
    while (true) {
      nowMillis = System.currentTimeMillis()
      tick++
      if (tick >= 2) {
        tick = 0
        shiftStep = (shiftStep + 1) % 6
      }
      delay(15_000L)
    }
  }

  LaunchedEffect(hintHighlighted) {
    if (hintHighlighted) {
      delay(2_800L)
      hintHighlighted = false
    }
  }

  val hintAlpha by
    animateFloatAsState(
      targetValue = if (hintHighlighted) 0.56f else 0.20f,
      animationSpec = tween(durationMillis = 600),
      label = "aod_hint_alpha",
    )

  // Gentle anti-burn-in pixel shift offsets (in px-friendly dp steps)
  val shiftOffset =
    remember(shiftStep) {
      when (shiftStep) {
        1 -> IntOffset(6, -10)
        2 -> IntOffset(-8, -4)
        3 -> IntOffset(4, 10)
        4 -> IntOffset(-6, 8)
        5 -> IntOffset(8, 2)
        else -> IntOffset.Zero
      }
    }

  val timeText =
    remember(nowMillis) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis)) }
  val dateText =
    remember(nowMillis) {
      SimpleDateFormat("EEE, d MMMM", Locale.getDefault()).format(Date(nowMillis))
    }

  BackHandler(enabled = true) { onWake() }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .zIndex(100f)
        .background(Color.Black)
        .pointerInput(Unit) {
          detectTapGestures(
            onTap = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onWake()
            },
          )
        }
        .pointerInput(Unit) {
          detectVerticalDragGestures(
            onDragStart = { dragAccum = 0f },
            onDragEnd = {
              if (kotlin.math.abs(dragAccum) > 60f) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onWake()
              }
              dragAccum = 0f
            },
            onVerticalDrag = { _, dragAmount -> dragAccum += dragAmount },
          )
        }
        .testTag("aod_sleep_overlay"),
  ) {
    Column(
      modifier =
        Modifier.align(Alignment.Center)
          .offset { shiftOffset }
          .padding(horizontal = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = timeText,
        color = Color.White.copy(alpha = 0.80f),
        fontFamily = OutfitClockFontFamily,
        fontSize = 72.sp,
        fontWeight = FontWeight.ExtraLight,
        letterSpacing = (-1.5).sp,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = dateText,
        style = MaterialTheme.typography.titleMedium,
        color = Color.White.copy(alpha = 0.56f),
        fontWeight = FontWeight.Normal,
      )
      Spacer(modifier = Modifier.height(20.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector =
            if (isCharging) Icons.Rounded.BatteryChargingFull
            else Icons.Rounded.BatteryStd,
          contentDescription = "Battery",
          tint =
            if (isCharging) Color(0xFF69F0AE).copy(alpha = 0.72f)
            else Color.White.copy(alpha = 0.50f),
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (isCharging) "$batteryPercent% • Charging" else "$batteryPercent%",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.52f),
        )
      }
    }

    Text(
      text = "Tap or swipe to wake",
      style = MaterialTheme.typography.labelMedium,
      color = Color.White.copy(alpha = hintAlpha),
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .padding(bottom = 52.dp)
          .testTag("aod_wake_hint"),
    )
  }
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
