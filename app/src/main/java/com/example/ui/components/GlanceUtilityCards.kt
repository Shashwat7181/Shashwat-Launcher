package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FluentTheme
import com.example.util.MathEvaluator
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Interactive Basic & Scientific Calculator card embedded inside the Left Glance Feed.
 */
@Composable
fun QuickCalculatorCard(
  glassOpacity: Float,
  modifier: Modifier = Modifier,
) {
  val acrylic = FluentTheme.acrylic
  val clipboard = LocalClipboardManager.current

  var expression by remember { mutableStateOf("") }
  var isScientific by remember { mutableStateOf(false) }
  val liveResult = remember(expression) { MathEvaluator.evaluateFormatted(expression) }

  FluentGlassSurface(
    modifier = modifier.fillMaxWidth().testTag("glance_calculator_card"),
    alphaOverride = glassOpacity.coerceIn(0.35f, 0.92f),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            Icons.Rounded.Calculate,
            contentDescription = null,
            tint = acrylic.accentColor,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Quick Calculator",
            style = MaterialTheme.typography.titleMedium,
            color = acrylic.primaryText,
          )
        }
        TextButton(
          onClick = { isScientific = !isScientific },
          modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("calc_toggle_scientific"),
        ) {
          Text(if (isScientific) "Basic" else "Sci", color = acrylic.accentColor)
        }
      }

      // Display Area
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(acrylic.primaryText.copy(alpha = 0.08f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = expression.ifEmpty { "0" },
            color = acrylic.primaryText,
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
          ) {
            Text(
              text = if (liveResult != null) "= $liveResult" else " ",
              color = acrylic.accentColor,
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
            )
            if (liveResult != null) {
              Spacer(modifier = Modifier.width(4.dp))
              IconButton(
                onClick = { clipboard.setText(AnnotatedString(liveResult)) },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(
                  Icons.Rounded.ContentCopy,
                  contentDescription = "Copy result",
                  tint = acrylic.secondaryText,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      AnimatedVisibility(visible = isScientific) {
        Column(
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(bottom = 6.dp),
        ) {
          val sciRows =
            listOf(
              listOf("sin(", "cos(", "tan(", "√("),
              listOf("log(", "ln(", "^", "π"),
            )
          sciRows.forEach { row ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              row.forEach { token ->
                CalcKey(
                  label = token.removeSuffix("("),
                  modifier = Modifier.weight(1f),
                  isAccent = false,
                  onClick = { expression += token },
                )
              }
            }
          }
        }
      }

      val basicRows =
        listOf(
          listOf("C", "(", ")", "÷"),
          listOf("7", "8", "9", "×"),
          listOf("4", "5", "6", "−"),
          listOf("1", "2", "3", "+"),
          listOf("0", ".", "⌫", "="),
        )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        basicRows.forEach { row ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            row.forEach { key ->
              val isOperator = key in listOf("÷", "×", "−", "+", "=")
              CalcKey(
                label = key,
                modifier = Modifier.weight(1f),
                isAccent = key == "=",
                isOperator = isOperator && key != "=",
                onClick = {
                  when (key) {
                    "C" -> expression = ""
                    "⌫" -> if (expression.isNotEmpty()) expression = expression.dropLast(1)
                    "=" -> if (liveResult != null) expression = liveResult
                    else -> expression += key
                  }
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CalcKey(
  label: String,
  modifier: Modifier = Modifier,
  isAccent: Boolean = false,
  isOperator: Boolean = false,
  onClick: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  val bg =
    when {
      isAccent -> acrylic.accentColor
      isOperator -> acrylic.accentColor.copy(alpha = 0.16f)
      else -> acrylic.primaryText.copy(alpha = 0.08f)
    }
  val contentColor =
    when {
      isAccent -> Color.White
      isOperator -> acrylic.accentColor
      else -> acrylic.primaryText
    }

  Box(
    modifier =
      modifier
        .height(48.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(bg)
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    if (label == "⌫") {
      Icon(
        Icons.AutoMirrored.Rounded.Backspace,
        contentDescription = "Backspace",
        tint = contentColor,
        modifier = Modifier.size(18.dp),
      )
    } else {
      Text(
        text = label,
        color = contentColor,
        fontSize = 15.sp,
        fontWeight = if (isAccent || isOperator) FontWeight.SemiBold else FontWeight.Medium,
      )
    }
  }
}

private enum class PomodoroPhase(val label: String, val durationSeconds: Int) {
  FOCUS("Focus", 25 * 60),
  SHORT_BREAK("Break", 5 * 60),
  LONG_BREAK("Long Break", 15 * 60),
}

/**
 * Daily Study / Pomodoro Focus Timer card inside the Left Glance Feed.
 */
@Composable
fun PomodoroTimerCard(
  glassOpacity: Float,
  modifier: Modifier = Modifier,
) {
  val acrylic = FluentTheme.acrylic

  var phase by remember { mutableStateOf(PomodoroPhase.FOCUS) }
  var remainingSeconds by remember { mutableIntStateOf(phase.durationSeconds) }
  var isRunning by remember { mutableStateOf(false) }
  var completedSessions by remember { mutableIntStateOf(0) }

  LaunchedEffect(isRunning, phase) {
    while (isRunning && remainingSeconds > 0) {
      delay(1_000L)
      remainingSeconds -= 1
      if (remainingSeconds == 0) {
        isRunning = false
        if (phase == PomodoroPhase.FOCUS) {
          completedSessions += 1
          phase = PomodoroPhase.SHORT_BREAK
        } else {
          phase = PomodoroPhase.FOCUS
        }
        remainingSeconds = phase.durationSeconds
      }
    }
  }

  val minutes = remainingSeconds / 60
  val seconds = remainingSeconds % 60
  val clockString = remember(minutes, seconds) { String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds) }
  val progress = (remainingSeconds.toFloat() / phase.durationSeconds.toFloat()).coerceIn(0f, 1f)

  FluentGlassSurface(
    modifier = modifier.fillMaxWidth().testTag("glance_pomodoro_card"),
    alphaOverride = glassOpacity.coerceIn(0.35f, 0.92f),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            Icons.Rounded.Timer,
            contentDescription = null,
            tint = acrylic.accentColor,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Study Focus Timer",
            style = MaterialTheme.typography.titleMedium,
            color = acrylic.primaryText,
          )
        }
        Text(
          text = "$completedSessions done",
          style = MaterialTheme.typography.labelLarge,
          color = acrylic.accentColor,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Mode pills
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PomodoroPhase.entries.forEach { entry ->
          val active = entry == phase
          Box(
            modifier =
              Modifier.weight(1f)
                .height(40.dp)
                .clip(FluentPillShape)
                .background(
                  if (active) acrylic.accentColor else acrylic.primaryText.copy(alpha = 0.09f)
                )
                .clickable {
                  isRunning = false
                  phase = entry
                  remainingSeconds = entry.durationSeconds
                },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = entry.label,
              color = if (active) Color.White else acrylic.primaryText,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Medium,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Circular progress dial
      Box(
        modifier = Modifier.size(132.dp),
        contentAlignment = Alignment.Center,
      ) {
        val trackColor = acrylic.primaryText.copy(alpha = 0.14f)
        val arcColor = acrylic.accentColor
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
          )
          drawArc(
            color = arcColor,
            startAngle = -90f,
            sweepAngle = 360f * progress,
            useCenter = false,
            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = clockString,
            style = MaterialTheme.typography.headlineMedium,
            color = acrylic.primaryText,
            fontWeight = FontWeight.Light,
          )
          Text(
            text = if (isRunning) "${phase.label}ing..." else "Paused",
            style = MaterialTheme.typography.labelSmall,
            color = acrylic.secondaryText,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = { isRunning = !isRunning },
          colors = ButtonDefaults.buttonColors(containerColor = acrylic.accentColor),
          shape = FluentPillShape,
          modifier = Modifier.sizeIn(minWidth = 112.dp, minHeight = 48.dp).testTag("pomodoro_toggle_button"),
        ) {
          Icon(
            imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isRunning) "Pause" else "Start")
        }
        OutlinedIconButton(
          onClick = {
            isRunning = false
            remainingSeconds = phase.durationSeconds
          },
          modifier = Modifier.size(48.dp).testTag("pomodoro_reset_button"),
        ) {
          Icon(
            Icons.Rounded.Replay,
            contentDescription = "Reset timer",
            tint = acrylic.primaryText,
          )
        }
      }
    }
  }
}
