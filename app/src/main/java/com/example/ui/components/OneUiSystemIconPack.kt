package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Minimalist One UI 7 line-glyph system icon variants matching crisp outlined
 * glyphs centered inside vibrant Super-Squircle gradient tiles.
 */
enum class OneUiSystemIconType(
  val topColor: Color,
  val bottomColor: Color,
  val glyphTint: Color = Color.White,
  val isLightTile: Boolean = false,
) {
  PHONE(Color(0xFF22D46B), Color(0xFF0EB453)),
  CONTACTS(Color(0xFF2896F3), Color(0xFF1570D6)),
  MESSAGES(Color(0xFFFFA726), Color(0xFFF5820D)),
  CAMERA(Color(0xFFA1A7CC), Color(0xFF848BB5)),
  GALLERY(Color(0xFFFFD029), Color(0xFFF3A20A)),
  PHOTOS(Color(0xFF62B5FA), Color(0xFF3C94EA)),
  SETTINGS(Color(0xFF5B82F7), Color(0xFF3F65E0)),
  FILES(Color(0xFFFFB726), Color(0xFFEC970A)),
  CLOCK(Color(0xFFFFFFFF), Color(0xFFF4F6FA), glyphTint = Color(0xFF2C313A), isLightTile = true),
  CALENDAR(Color(0xFF27C8DC), Color(0xFF00A7BE)),
  CALCULATOR(Color(0xFF26D93B), Color(0xFF0DBF22)),
  MUSIC(Color(0xFF5EB4FF), Color(0xFF3B92E8)),
  VIDEO(Color(0xFF9D84F5), Color(0xFF7D62E5)),
  RECORDER(Color(0xFFFFFFFF), Color(0xFFF4F6FA), glyphTint = Color(0xFFFF6448), isLightTile = true),
  DOWNLOADS(Color(0xFF18C964), Color(0xFF0AA64E)),
  EMAIL(Color(0xFFFF6349), Color(0xFFE64830)),
  NOTES(Color(0xFFFF6E52), Color(0xFFE84F35)),
  BROWSER(Color(0xFF6F6BF5), Color(0xFF534EE0)),
  WEATHER(Color(0xFF60B6FC), Color(0xFF3A95EB)),
  RADIO(Color(0xFFA2A6CC), Color(0xFF868BB6)),
  SECURITY(Color(0xFF4E6480), Color(0xFF374B64)),
  STORE(Color(0xFF61B8FC), Color(0xFF3D98EB)),
}

/**
 * Resolves a [OneUiSystemIconType] for built-in system and utility apps, while explicitly
 * preserving Chrome as a circular icon and leaving third-party brand apps untouched.
 */
fun resolveOneUiSystemIcon(packageName: String?, label: String): OneUiSystemIconType? {
  if (isCircularPreferredIcon(packageName, label)) return null

  val pkg = packageName?.trim()?.lowercase().orEmpty()
  val name = label.trim().lowercase()

  // Preserve distinct third-party / Google flagship brand icons
  if (
    pkg.startsWith("com.google.android.youtube") ||
      pkg == "com.google.android.gm" ||
      pkg == "com.google.android.apps.docs" ||
      pkg == "com.google.android.apps.maps" ||
      pkg == "com.android.vending" ||
      pkg.startsWith("com.whatsapp") ||
      pkg.startsWith("com.instagram") ||
      pkg.startsWith("com.spotify") ||
      pkg.startsWith("org.telegram")
  ) {
    return null
  }

  return when {
    pkg in setOf(
      "com.android.dialer",
      "com.google.android.dialer",
      "com.samsung.android.dialer",
      "com.android.phone",
      "com.android.contacts.activities.DialtactsActivity",
      "com.miui.contacts",
      "com.oplus.dialer",
    ) || (pkg.isEmpty() && name in setOf("phone", "dialer", "calls")) ||
      name == "phone" -> OneUiSystemIconType.PHONE

    pkg in setOf(
      "com.android.contacts",
      "com.google.android.contacts",
      "com.samsung.android.app.contacts",
      "com.oplus.contacts",
    ) || name in setOf("contacts", "people") -> OneUiSystemIconType.CONTACTS

    pkg in setOf(
      "com.android.messaging",
      "com.android.mms",
      "com.google.android.apps.messaging",
      "com.samsung.android.messaging",
      "com.miui.mms",
    ) || name in setOf("messages", "messaging", "sms") -> OneUiSystemIconType.MESSAGES

    pkg in setOf(
      "com.android.camera",
      "com.android.camera2",
      "com.google.android.googlecamera",
      "com.sec.android.app.camera",
      "com.oplus.camera",
      "com.miui.camera",
      "com.oneplus.camera",
    ) || name == "camera" -> OneUiSystemIconType.CAMERA

    pkg in setOf(
      "com.android.gallery",
      "com.android.gallery3d",
      "com.sec.android.gallery3d",
      "com.miui.gallery",
      "com.coloros.gallery3d",
      "com.oneplus.gallery",
    ) || name in setOf("gallery", "my gallery") -> OneUiSystemIconType.GALLERY

    pkg == "com.android.settings" ||
      pkg == "com.miui.securitycenter.settings" ||
      name == "settings" -> OneUiSystemIconType.SETTINGS

    pkg in setOf(
      "com.android.documentsui",
      "com.google.android.documentsui",
      "com.google.android.apps.nbu.files",
      "com.sec.android.app.myfiles",
      "com.mi.android.globalfileexplorer",
      "com.coloros.filemanager",
    ) || name in setOf("files", "my files", "file manager") -> OneUiSystemIconType.FILES

    pkg in setOf(
      "com.android.deskclock",
      "com.google.android.deskclock",
      "com.sec.android.app.clockpackage",
      "com.coloros.alarmclock",
    ) || name == "clock" -> OneUiSystemIconType.CLOCK

    pkg in setOf(
      "com.android.calendar",
      "com.google.android.calendar",
      "com.samsung.android.calendar",
    ) || name == "calendar" -> OneUiSystemIconType.CALENDAR

    pkg in setOf(
      "com.android.calculator2",
      "com.google.android.calculator",
      "com.sec.android.app.popupcalculator",
      "com.miui.calculator",
      "com.coloros.calculator",
    ) || name == "calculator" -> OneUiSystemIconType.CALCULATOR

    pkg in setOf(
      "com.android.music",
      "com.sec.android.app.music",
      "com.google.android.music",
      "com.miui.player",
    ) || name in setOf("music", "samsung music") -> OneUiSystemIconType.MUSIC

    pkg in setOf(
      "com.samsung.android.video",
      "com.miui.videoplayer",
      "com.coloros.video",
    ) || name in setOf("video", "videos", "video player") -> OneUiSystemIconType.VIDEO

    pkg in setOf(
      "com.android.soundrecorder",
      "com.google.android.apps.recorder",
      "com.sec.android.app.voicenote",
      "com.coloros.soundrecorder",
    ) || name in setOf("recorder", "voice recorder", "sound recorder") -> OneUiSystemIconType.RECORDER

    pkg in setOf(
      "com.android.providers.downloads.ui",
      "com.android.downloads",
    ) || name == "downloads" -> OneUiSystemIconType.DOWNLOADS

    pkg in setOf(
      "com.android.email",
      "com.samsung.android.email.provider",
    ) || name in setOf("email", "mail") -> OneUiSystemIconType.EMAIL

    pkg in setOf(
      "com.samsung.android.app.notes",
      "com.google.android.keep",
      "com.miui.notes",
      "com.coloros.note",
    ) || name in setOf("notes", "samsung notes", "keep notes") -> OneUiSystemIconType.NOTES

    pkg in setOf(
      "com.android.browser",
      "com.sec.android.app.sbrowser",
      "com.sec.android.app.sbrowser.beta",
      "org.chromium.webview_shell",
    ) || name in setOf("browser", "internet", "samsung internet") -> OneUiSystemIconType.BROWSER

    pkg in setOf(
      "com.sec.android.daemonapp",
      "com.google.android.apps.weather",
      "com.miui.weather2",
    ) || name == "weather" -> OneUiSystemIconType.WEATHER

    pkg in setOf(
      "com.android.fmradio",
      "com.sec.android.app.fm",
      "com.miui.fm",
    ) || name in setOf("fm radio", "radio") -> OneUiSystemIconType.RADIO

    pkg in setOf(
      "com.samsung.android.lool",
      "com.miui.securitycenter",
    ) || name in setOf("device care", "security") -> OneUiSystemIconType.SECURITY

    pkg in setOf(
      "com.sec.android.app.samsungapps",
      "com.xiaomi.market",
    ) || name in setOf("galaxy store", "app market") -> OneUiSystemIconType.STORE

    else -> null
  }
}

/**
 * Renders a crisp Samsung One UI 7 Super-Squircle tile with a custom geometric line-art glyph.
 * Zero extra bitmaps are allocated; renders via single-pass Compose Canvas primitives.
 */
@Composable
fun OneUiSystemIconTile(
  type: OneUiSystemIconType,
  modifier: Modifier = Modifier,
  tilePadding: Dp = 11.dp,
  showLightTileHairline: Boolean = true,
  shape: Shape? = null,
) {
  val gradient =
    remember(type) {
      Brush.linearGradient(colors = listOf(type.topColor, type.bottomColor))
    }
  val textMeasurer = if (type == OneUiSystemIconType.CALENDAR) rememberTextMeasurer() else null
  val todayNumber =
    remember(type) {
      if (type == OneUiSystemIconType.CALENDAR) {
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH).toString()
      } else {
        ""
      }
    }

  val borderModifier =
    if (type.isLightTile && showLightTileHairline && shape != null) {
      Modifier.border(0.75.dp, Color.Black.copy(alpha = 0.09f), shape)
    } else {
      Modifier
    }

  Box(
    modifier = modifier.fillMaxSize().background(gradient).then(borderModifier),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(tilePadding)
          .drawWithCache {
            val s = minOf(size.width, size.height)
            val strokeW = (s * 0.072f).coerceIn(1.3f, 5.2f)
            val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val tint = type.glyphTint
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val cachedPath = buildCachedSystemGlyphPath(type, w, h, cx, cy)
            val calendarTextLayout =
              if (type == OneUiSystemIconType.CALENDAR && textMeasurer != null && todayNumber.isNotEmpty() && w >= 32f) {
                val fontSizeSp = (s * 0.11f).coerceIn(8f, 15f).sp
                textMeasurer.measure(
                  text = todayNumber,
                  style = TextStyle(color = tint, fontSize = fontSizeSp, fontWeight = FontWeight.Bold),
                )
              } else {
                null
              }

            onDrawBehind {
              when (type) {
                OneUiSystemIconType.PHONE ->
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                OneUiSystemIconType.CONTACTS -> drawContactsGlyph(tint, stroke)
                OneUiSystemIconType.MESSAGES -> {
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                  drawLine(tint, Offset(w * 0.28f, h * 0.40f), Offset(w * 0.72f, h * 0.40f), strokeWidth = strokeW, cap = StrokeCap.Round)
                  drawLine(tint, Offset(w * 0.28f, h * 0.54f), Offset(w * 0.58f, h * 0.54f), strokeWidth = strokeW, cap = StrokeCap.Round)
                }
                OneUiSystemIconType.CAMERA -> {
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                  drawCircle(color = tint, radius = s * 0.17f, center = Offset(w * 0.50f, h * 0.55f), style = stroke)
                }
                OneUiSystemIconType.GALLERY -> drawGalleryFlowerGlyph(tint, stroke)
                OneUiSystemIconType.PHOTOS -> {
                  drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.16f),
                    size = Size(w * 0.76f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke,
                  )
                  drawCircle(color = tint, radius = w * 0.07f, center = Offset(w * 0.33f, h * 0.36f), style = stroke)
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                }
                OneUiSystemIconType.SETTINGS -> {
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                  drawCircle(color = tint, radius = s * 0.42f * 0.36f, center = center, style = stroke)
                }
                OneUiSystemIconType.FILES -> {
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                  drawLine(tint, Offset(w * 0.12f, h * 0.41f), Offset(w * 0.88f, h * 0.41f), strokeWidth = strokeW)
                }
                OneUiSystemIconType.CLOCK -> drawClockGlyph(tint, stroke)
                OneUiSystemIconType.CALENDAR -> {
                  drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.20f),
                    size = Size(w * 0.76f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke,
                  )
                  drawLine(tint, Offset(w * 0.32f, h * 0.12f), Offset(w * 0.32f, h * 0.25f), strokeWidth = strokeW, cap = StrokeCap.Round)
                  drawLine(tint, Offset(w * 0.68f, h * 0.12f), Offset(w * 0.68f, h * 0.25f), strokeWidth = strokeW, cap = StrokeCap.Round)
                  drawLine(tint, Offset(w * 0.13f, h * 0.38f), Offset(w * 0.87f, h * 0.38f), strokeWidth = strokeW)
                  if (calendarTextLayout != null) {
                    drawText(
                      textLayoutResult = calendarTextLayout,
                      topLeft =
                        Offset(
                          x = center.x - calendarTextLayout.size.width / 2f,
                          y = h * 0.62f - calendarTextLayout.size.height / 2f,
                        ),
                    )
                  }
                }
                OneUiSystemIconType.CALCULATOR -> drawCalculatorGlyph(tint, strokeW)
                OneUiSystemIconType.MUSIC -> {
                  drawCircle(color = tint, radius = w * 0.14f, center = Offset(w * 0.37f, h * 0.72f), style = stroke)
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                }
                OneUiSystemIconType.VIDEO -> {
                  drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.11f, h * 0.17f),
                    size = Size(w * 0.78f, h * 0.66f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke,
                  )
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                }
                OneUiSystemIconType.RECORDER -> drawRecorderGlyph(tint, strokeW)
                OneUiSystemIconType.DOWNLOADS -> {
                  drawCircle(color = tint, radius = s * 0.43f, center = center, style = stroke)
                  drawLine(tint, Offset(center.x, h * 0.27f), Offset(center.x, h * 0.66f), strokeWidth = strokeW, cap = StrokeCap.Round)
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                }
                OneUiSystemIconType.EMAIL -> {
                  drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.20f),
                    size = Size(w * 0.80f, h * 0.60f),
                    cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
                    style = stroke,
                  )
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                }
                OneUiSystemIconType.NOTES -> drawNotesGlyph(tint, stroke)
                OneUiSystemIconType.BROWSER -> drawBrowserGlyph(tint, stroke)
                OneUiSystemIconType.WEATHER -> {
                  drawCircle(color = tint, radius = w * 0.13f, center = Offset(w * 0.33f, h * 0.34f), style = stroke)
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                }
                OneUiSystemIconType.RADIO -> drawRadioGlyph(tint, stroke, strokeW)
                OneUiSystemIconType.SECURITY -> {
                  cachedPath?.let { drawPath(it, color = tint, style = stroke) }
                  drawCircle(color = tint, radius = w * 0.08f, center = Offset(center.x, h * 0.44f), style = stroke)
                  drawLine(tint, Offset(center.x, h * 0.52f), Offset(center.x, h * 0.63f), strokeWidth = strokeW, cap = StrokeCap.Round)
                }
                OneUiSystemIconType.STORE -> drawStoreGlyph(tint, stroke)
              }
            }
          },
    )
  }
}

private fun buildCachedSystemGlyphPath(
  type: OneUiSystemIconType,
  w: Float,
  h: Float,
  cx: Float,
  cy: Float,
): Path? =
  when (type) {
    OneUiSystemIconType.PHONE ->
      Path().apply {
        moveTo(w * 0.24f, h * 0.14f)
        lineTo(w * 0.36f, h * 0.14f)
        cubicTo(w * 0.40f, h * 0.14f, w * 0.43f, h * 0.18f, w * 0.44f, h * 0.23f)
        lineTo(w * 0.46f, h * 0.32f)
        cubicTo(w * 0.47f, h * 0.36f, w * 0.44f, h * 0.40f, w * 0.40f, h * 0.42f)
        lineTo(w * 0.36f, h * 0.45f)
        cubicTo(w * 0.41f, h * 0.54f, w * 0.46f, h * 0.59f, w * 0.55f, h * 0.64f)
        lineTo(w * 0.58f, h * 0.60f)
        cubicTo(w * 0.60f, h * 0.56f, w * 0.64f, h * 0.53f, w * 0.68f, h * 0.54f)
        lineTo(w * 0.77f, h * 0.56f)
        cubicTo(w * 0.82f, h * 0.57f, w * 0.86f, h * 0.60f, w * 0.86f, h * 0.64f)
        lineTo(w * 0.86f, h * 0.76f)
        cubicTo(w * 0.86f, h * 0.82f, w * 0.81f, h * 0.86f, w * 0.74f, h * 0.86f)
        cubicTo(w * 0.39f, h * 0.84f, w * 0.16f, h * 0.61f, w * 0.14f, h * 0.26f)
        cubicTo(w * 0.14f, h * 0.19f, w * 0.18f, h * 0.14f, w * 0.24f, h * 0.14f)
        close()
      }

    OneUiSystemIconType.MESSAGES ->
      Path().apply {
        moveTo(w * 0.22f, h * 0.17f)
        lineTo(w * 0.78f, h * 0.17f)
        cubicTo(w * 0.86f, h * 0.17f, w * 0.90f, h * 0.22f, w * 0.90f, h * 0.30f)
        lineTo(w * 0.90f, h * 0.62f)
        cubicTo(w * 0.90f, h * 0.70f, w * 0.86f, h * 0.75f, w * 0.78f, h * 0.75f)
        lineTo(w * 0.40f, h * 0.75f)
        lineTo(w * 0.20f, h * 0.88f)
        lineTo(w * 0.22f, h * 0.75f)
        cubicTo(w * 0.14f, h * 0.74f, w * 0.10f, h * 0.69f, w * 0.10f, h * 0.62f)
        lineTo(w * 0.10f, h * 0.30f)
        cubicTo(w * 0.10f, h * 0.22f, w * 0.14f, h * 0.17f, w * 0.22f, h * 0.17f)
        close()
      }

    OneUiSystemIconType.CAMERA ->
      Path().apply {
        moveTo(w * 0.18f, h * 0.28f)
        lineTo(w * 0.31f, h * 0.28f)
        lineTo(w * 0.37f, h * 0.17f)
        lineTo(w * 0.63f, h * 0.17f)
        lineTo(w * 0.69f, h * 0.28f)
        lineTo(w * 0.82f, h * 0.28f)
        cubicTo(w * 0.88f, h * 0.28f, w * 0.91f, h * 0.32f, w * 0.91f, h * 0.38f)
        lineTo(w * 0.91f, h * 0.73f)
        cubicTo(w * 0.91f, h * 0.79f, w * 0.88f, h * 0.83f, w * 0.82f, h * 0.83f)
        lineTo(w * 0.18f, h * 0.83f)
        cubicTo(w * 0.12f, h * 0.83f, w * 0.09f, h * 0.79f, w * 0.09f, h * 0.73f)
        lineTo(w * 0.09f, h * 0.38f)
        cubicTo(w * 0.09f, h * 0.32f, w * 0.12f, h * 0.28f, w * 0.18f, h * 0.28f)
        close()
      }

    OneUiSystemIconType.PHOTOS ->
      Path().apply {
        moveTo(w * 0.16f, h * 0.75f)
        lineTo(w * 0.42f, h * 0.50f)
        lineTo(w * 0.56f, h * 0.64f)
        lineTo(w * 0.68f, h * 0.52f)
        lineTo(w * 0.84f, h * 0.74f)
      }

    OneUiSystemIconType.SETTINGS -> {
      val outerR = minOf(w, h) * 0.42f
      val innerR = outerR * 0.74f
      val totalSteps = 8 * 4
      Path().apply {
        for (i in 0 until totalSteps) {
          val angle = (i.toDouble() / totalSteps) * 2.0 * PI
          val stepMod = i % 4
          val r = if (stepMod == 1 || stepMod == 2) outerR else innerR
          val px = cx + (r * cos(angle)).toFloat()
          val py = cy + (r * sin(angle)).toFloat()
          if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
      }
    }

    OneUiSystemIconType.FILES ->
      Path().apply {
        moveTo(w * 0.10f, h * 0.25f)
        cubicTo(w * 0.10f, h * 0.20f, w * 0.14f, h * 0.18f, w * 0.20f, h * 0.18f)
        lineTo(w * 0.39f, h * 0.18f)
        lineTo(w * 0.48f, h * 0.27f)
        lineTo(w * 0.82f, h * 0.27f)
        cubicTo(w * 0.87f, h * 0.27f, w * 0.90f, h * 0.31f, w * 0.90f, h * 0.36f)
        lineTo(w * 0.90f, h * 0.73f)
        cubicTo(w * 0.90f, h * 0.79f, w * 0.86f, h * 0.82f, w * 0.80f, h * 0.82f)
        lineTo(w * 0.20f, h * 0.82f)
        cubicTo(w * 0.14f, h * 0.82f, w * 0.10f, h * 0.79f, w * 0.10f, h * 0.73f)
        close()
      }

    OneUiSystemIconType.MUSIC ->
      Path().apply {
        moveTo(w * 0.51f, h * 0.72f)
        lineTo(w * 0.51f, h * 0.18f)
        cubicTo(w * 0.65f, h * 0.20f, w * 0.76f, h * 0.28f, w * 0.77f, h * 0.40f)
      }

    OneUiSystemIconType.VIDEO ->
      Path().apply {
        moveTo(w * 0.42f, h * 0.36f)
        lineTo(w * 0.66f, h * 0.50f)
        lineTo(w * 0.42f, h * 0.64f)
        close()
      }

    OneUiSystemIconType.DOWNLOADS ->
      Path().apply {
        moveTo(w * 0.33f, h * 0.52f)
        lineTo(cx, h * 0.69f)
        lineTo(w * 0.67f, h * 0.52f)
      }

    OneUiSystemIconType.EMAIL ->
      Path().apply {
        moveTo(w * 0.14f, h * 0.26f)
        lineTo(cx, h * 0.53f)
        lineTo(w * 0.86f, h * 0.26f)
      }

    OneUiSystemIconType.WEATHER ->
      Path().apply {
        moveTo(w * 0.30f, h * 0.76f)
        lineTo(w * 0.74f, h * 0.76f)
        cubicTo(w * 0.86f, h * 0.76f, w * 0.90f, h * 0.62f, w * 0.82f, h * 0.54f)
        cubicTo(w * 0.80f, h * 0.45f, w * 0.71f, h * 0.41f, w * 0.64f, h * 0.44f)
        cubicTo(w * 0.60f, h * 0.34f, w * 0.45f, h * 0.33f, w * 0.40f, h * 0.45f)
        cubicTo(w * 0.27f, h * 0.45f, w * 0.20f, h * 0.57f, w * 0.22f, h * 0.67f)
        cubicTo(w * 0.23f, h * 0.72f, w * 0.26f, h * 0.76f, w * 0.30f, h * 0.76f)
        close()
      }

    OneUiSystemIconType.SECURITY ->
      Path().apply {
        moveTo(cx, h * 0.12f)
        lineTo(w * 0.84f, h * 0.24f)
        lineTo(w * 0.84f, h * 0.52f)
        cubicTo(w * 0.84f, h * 0.70f, w * 0.68f, h * 0.82f, cx, h * 0.89f)
        cubicTo(w * 0.32f, h * 0.82f, w * 0.16f, h * 0.70f, w * 0.16f, h * 0.52f)
        lineTo(w * 0.16f, h * 0.24f)
        close()
      }

    else -> null
  }

private fun DrawScope.drawContactsGlyph(color: Color, stroke: Stroke) {
  val w = size.width
  val h = size.height
  val radius = minOf(w, h) * 0.43f
  drawCircle(color = color, radius = radius, center = center, style = stroke)
  drawCircle(
    color = color,
    radius = radius * 0.33f,
    center = Offset(center.x, center.y - radius * 0.24f),
    style = stroke,
  )
  drawArc(
    color = color,
    startAngle = 205f,
    sweepAngle = 130f,
    useCenter = false,
    topLeft = Offset(center.x - radius * 0.66f, center.y + radius * 0.16f),
    size = Size(radius * 1.32f, radius * 0.96f),
    style = stroke,
  )
}

private fun DrawScope.drawGalleryFlowerGlyph(color: Color, stroke: Stroke) {
  val r = minOf(size.width, size.height) * 0.18f
  for (i in 0 until 6) {
    val angleDeg = i * 60f
    rotate(degrees = angleDeg, pivot = center) {
      drawRoundRect(
        color = color,
        topLeft = Offset(center.x - r * 0.62f, center.y - r * 2.25f),
        size = Size(r * 1.24f, r * 1.85f),
        cornerRadius = CornerRadius(r * 0.62f, r * 0.62f),
        style = stroke,
      )
    }
  }
}

private fun DrawScope.drawClockGlyph(color: Color, stroke: Stroke) {
  val r = minOf(size.width, size.height) * 0.42f
  drawCircle(color = color, radius = r, center = center, style = stroke)
  drawLine(
    color = color,
    start = center,
    end = Offset(center.x, center.y - r * 0.56f),
    strokeWidth = stroke.width,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = color,
    start = center,
    end = Offset(center.x + r * 0.42f, center.y + r * 0.20f),
    strokeWidth = stroke.width,
    cap = StrokeCap.Round,
  )
}

private fun DrawScope.drawCalculatorGlyph(color: Color, strokeW: Float) {
  val w = size.width
  val h = size.height
  val arm = minOf(w, h) * 0.12f
  // Top-left '+'
  val p1 = Offset(w * 0.28f, h * 0.28f)
  drawLine(color, Offset(p1.x - arm, p1.y), Offset(p1.x + arm, p1.y), strokeW, StrokeCap.Round)
  drawLine(color, Offset(p1.x, p1.y - arm), Offset(p1.x, p1.y + arm), strokeW, StrokeCap.Round)
  // Top-right '-'
  val p2 = Offset(w * 0.72f, h * 0.28f)
  drawLine(color, Offset(p2.x - arm, p2.y), Offset(p2.x + arm, p2.y), strokeW, StrokeCap.Round)
  // Bottom-left 'x'
  val p3 = Offset(w * 0.28f, h * 0.70f)
  val d = arm * 0.82f
  drawLine(color, Offset(p3.x - d, p3.y - d), Offset(p3.x + d, p3.y + d), strokeW, StrokeCap.Round)
  drawLine(color, Offset(p3.x + d, p3.y - d), Offset(p3.x - d, p3.y + d), strokeW, StrokeCap.Round)
  // Bottom-right '=' / division dot look
  val p4 = Offset(w * 0.72f, h * 0.70f)
  drawLine(color, Offset(p4.x - arm, p4.y), Offset(p4.x + arm, p4.y), strokeW, StrokeCap.Round)
  drawCircle(color, radius = strokeW * 0.55f, center = Offset(p4.x, p4.y - arm * 0.72f))
  drawCircle(color, radius = strokeW * 0.55f, center = Offset(p4.x, p4.y + arm * 0.72f))
}

private fun DrawScope.drawRecorderGlyph(color: Color, strokeW: Float) {
  val w = size.width
  val h = size.height
  val bars = listOf(0.20f to 0.16f, 0.35f to 0.30f, 0.50f to 0.42f, 0.65f to 0.28f, 0.80f to 0.16f)
  for ((xFrac, halfHeightFrac) in bars) {
    val x = w * xFrac
    val dy = h * halfHeightFrac
    drawLine(
      color = color,
      start = Offset(x, center.y - dy),
      end = Offset(x, center.y + dy),
      strokeWidth = strokeW,
      cap = StrokeCap.Round,
    )
  }
}

private fun DrawScope.drawNotesGlyph(color: Color, stroke: Stroke) {
  val w = size.width
  val h = size.height
  drawRoundRect(
    color = color,
    topLeft = Offset(w * 0.18f, h * 0.16f),
    size = Size(w * 0.64f, h * 0.72f),
    cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
    style = stroke,
  )
  drawLine(color, Offset(w * 0.34f, h * 0.10f), Offset(w * 0.34f, h * 0.22f), strokeWidth = stroke.width, cap = StrokeCap.Round)
  drawLine(color, Offset(w * 0.50f, h * 0.10f), Offset(w * 0.50f, h * 0.22f), strokeWidth = stroke.width, cap = StrokeCap.Round)
  drawLine(color, Offset(w * 0.66f, h * 0.10f), Offset(w * 0.66f, h * 0.22f), strokeWidth = stroke.width, cap = StrokeCap.Round)
  drawLine(color, Offset(w * 0.32f, h * 0.44f), Offset(w * 0.68f, h * 0.44f), strokeWidth = stroke.width, cap = StrokeCap.Round)
  drawLine(color, Offset(w * 0.32f, h * 0.61f), Offset(w * 0.58f, h * 0.61f), strokeWidth = stroke.width, cap = StrokeCap.Round)
}

private fun DrawScope.drawBrowserGlyph(color: Color, stroke: Stroke) {
  val r = minOf(size.width, size.height) * 0.31f
  drawCircle(color = color, radius = r, center = center, style = stroke)
  rotate(degrees = -28f, pivot = center) {
    drawOval(
      color = color,
      topLeft = Offset(center.x - r * 1.45f, center.y - r * 0.42f),
      size = Size(r * 2.90f, r * 0.84f),
      style = stroke,
    )
  }
}

private fun DrawScope.drawRadioGlyph(color: Color, stroke: Stroke, strokeW: Float) {
  val w = size.width
  val h = size.height
  drawLine(color, Offset(w * 0.24f, h * 0.33f), Offset(w * 0.70f, h * 0.15f), strokeWidth = strokeW, cap = StrokeCap.Round)
  drawRoundRect(
    color = color,
    topLeft = Offset(w * 0.11f, h * 0.33f),
    size = Size(w * 0.78f, h * 0.50f),
    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
    style = stroke,
  )
  drawCircle(color = color, radius = w * 0.11f, center = Offset(w * 0.33f, h * 0.58f), style = stroke)
  drawLine(color, Offset(w * 0.56f, h * 0.51f), Offset(w * 0.76f, h * 0.51f), strokeWidth = strokeW, cap = StrokeCap.Round)
  drawLine(color, Offset(w * 0.56f, h * 0.65f), Offset(w * 0.76f, h * 0.65f), strokeWidth = strokeW, cap = StrokeCap.Round)
}

private fun DrawScope.drawStoreGlyph(color: Color, stroke: Stroke) {
  val w = size.width
  val h = size.height
  drawRoundRect(
    color = color,
    topLeft = Offset(w * 0.16f, h * 0.32f),
    size = Size(w * 0.68f, h * 0.54f),
    cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
    style = stroke,
  )
  drawArc(
    color = color,
    startAngle = 180f,
    sweepAngle = 180f,
    useCenter = false,
    topLeft = Offset(w * 0.34f, h * 0.14f),
    size = Size(w * 0.32f, h * 0.34f),
    style = stroke,
  )
}
