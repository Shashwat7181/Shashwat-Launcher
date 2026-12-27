package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HomeClockStyle
import com.example.ui.theme.FluentTheme
import com.example.ui.theme.HomeClockAnalogDigitalStyle
import com.example.ui.theme.HomeClockBoldStackStyle
import com.example.ui.theme.HomeClockTextStyle
import com.example.ui.theme.HomeDateTextStyle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders one of three flagship Home Screen clock styles behind a soft ambient radial glow
 * for effortless legibility over bright or dark custom wallpapers.
 */
@Composable
fun HomeClockWidget(
  clockStyle: HomeClockStyle,
  nowMillis: Long,
  dateText: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val acrylic = FluentTheme.acrylic
  val dateObj = remember(nowMillis) { Date(nowMillis) }
  val fullTime = remember(nowMillis) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(dateObj) }
  val hourText = remember(nowMillis) { SimpleDateFormat("HH", Locale.getDefault()).format(dateObj) }
  val minuteText = remember(nowMillis) { SimpleDateFormat("mm", Locale.getDefault()).format(dateObj) }
  val calendar =
    remember(nowMillis) {
      Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
  val hours = calendar.get(Calendar.HOUR)
  val minutes = calendar.get(Calendar.MINUTE)

  Box(
    modifier =
      modifier
        .drawWithCache {
          val glowCenter = Offset(x = size.width * 0.42f, y = size.height * 0.50f)
          val glowRadius = maxOf(size.width, size.height) * 0.95f
          val darkCushionBrush =
            Brush.radialGradient(
              colors = listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent),
              center = glowCenter,
              radius = glowRadius,
            )
          val accentHaloRadius = glowRadius * 0.72f
          val accentHaloBrush =
            Brush.radialGradient(
              colors = listOf(acrylic.accentColor.copy(alpha = 0.16f), Color.Transparent),
              center = glowCenter,
              radius = accentHaloRadius,
            )
          onDrawBehind {
            drawCircle(brush = darkCushionBrush, radius = glowRadius, center = glowCenter)
            drawCircle(brush = accentHaloBrush, radius = accentHaloRadius, center = glowCenter)
          }
        }
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 4.dp, vertical = 2.dp)
        .testTag("home_clock_text"),
  ) {
    AnimatedContent(
      targetState = clockStyle,
      transitionSpec = {
        (fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
          scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.82f))) togetherWith
          fadeOut()
      },
      label = "home_clock_style_transition",
    ) { style ->
      when (style) {
        HomeClockStyle.CLASSIC_THIN -> {
          Text(
            text = fullTime,
            style = HomeClockTextStyle,
            color = Color.White,
          )
        }

        HomeClockStyle.MODERN_BOLD_STACK -> {
          Column(verticalArrangement = Arrangement.spacedBy((-8).dp)) {
            Text(
              text = hourText,
              style = HomeClockBoldStackStyle,
              color = Color.White,
            )
            Text(
              text = minuteText,
              style = HomeClockBoldStackStyle,
              color = acrylic.accentColor,
            )
          }
        }

        HomeClockStyle.MINIMAL_ANALOG_DIGITAL -> {
          Row(verticalAlignment = Alignment.CenterVertically) {
            FluentAnalogDial(
              hours = hours,
              minutes = minutes,
              accentColor = acrylic.accentColor,
              dialSize = 58.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = fullTime,
                style = HomeClockAnalogDigitalStyle,
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(1.dp))
              Text(
                text = dateText,
                style = HomeDateTextStyle.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.82f),
              )
            }
          }
        }
      }
    }
  }
}

/** Compact circular Fluent analog dial with specular bezel and crisp tick markers. */
@Composable
fun FluentAnalogDial(
  hours: Int,
  minutes: Int,
  accentColor: Color,
  dialSize: Dp = 56.dp,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier.size(dialSize).drawWithCache {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val bezelBrush =
          Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.08f))
          )
        val bezelStroke = Stroke(width = 2.dp.toPx())
        val majorStroke = 2.dp.toPx()
        val minorStroke = 1.dp.toPx()
        val hourStroke = 3.dp.toPx()
        val minStroke = 2.dp.toPx()
        val capRadius = 3.dp.toPx()
        val innerCapRadius = 1.2.dp.toPx()

        val tickLines =
          Array(12) { i ->
            val angle = (i * 30.0 - 90.0) * (PI / 180.0)
            val isMajor = i % 3 == 0
            val innerR = radius * (if (isMajor) 0.72f else 0.80f)
            val outerR = radius * 0.88f
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            Triple(
              Offset(center.x + cosA * innerR, center.y + sinA * innerR),
              Offset(center.x + cosA * outerR, center.y + sinA * outerR),
              isMajor,
            )
          }

        val hourAngle = ((hours % 12 + minutes / 60f) * 30.0 - 90.0) * (PI / 180.0)
        val hourLen = radius * 0.46f
        val hourEnd =
          Offset(center.x + (cos(hourAngle) * hourLen).toFloat(), center.y + (sin(hourAngle) * hourLen).toFloat())

        val minAngle = (minutes * 6.0 - 90.0) * (PI / 180.0)
        val minLen = radius * 0.68f
        val minEnd =
          Offset(center.x + (cos(minAngle) * minLen).toFloat(), center.y + (sin(minAngle) * minLen).toFloat())

        onDrawBehind {
          drawCircle(color = Color.Black.copy(alpha = 0.34f), radius = radius, center = center)
          drawCircle(brush = bezelBrush, radius = radius - 1.5f, center = center, style = bezelStroke)
          for ((start, end, isMajor) in tickLines) {
            drawLine(
              color = Color.White.copy(alpha = if (isMajor) 0.90f else 0.45f),
              start = start,
              end = end,
              strokeWidth = if (isMajor) majorStroke else minorStroke,
              cap = StrokeCap.Round,
            )
          }
          drawLine(color = Color.White, start = center, end = hourEnd, strokeWidth = hourStroke, cap = StrokeCap.Round)
          drawLine(color = Color.White.copy(alpha = 0.92f), start = center, end = minEnd, strokeWidth = minStroke, cap = StrokeCap.Round)
          drawCircle(color = accentColor, radius = capRadius, center = center)
          drawCircle(color = Color.White, radius = innerCapRadius, center = center)
        }
      },
  )
}
