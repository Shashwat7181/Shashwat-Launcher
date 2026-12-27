package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WeatherCityResult
import com.example.data.model.WeatherData
import com.example.data.model.WeatherState
import com.example.data.repository.WeatherRepository
import com.example.ui.theme.FluentTheme
import com.example.ui.theme.OutfitClockFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Live Fluent Acrylic Weather Widget Card for the Left Glance Feed and Home Screen.
 * Designed and developed by Shashwat Mishra.
 */
@Composable
fun WeatherWidgetCard(
  weatherState: WeatherState,
  configuredCity: String,
  isPinnedToHome: Boolean,
  glassOpacity: Float,
  onRefresh: () -> Unit,
  onOpenCityPicker: () -> Unit,
  onTogglePinToHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val acrylic = FluentTheme.acrylic
  val data = weatherState.data
  val iconSpec = remember(data?.weatherCode, data?.isDay) {
    resolveWeatherVisual(data?.weatherCode ?: 0, data?.isDay ?: true)
  }

  FluentGlassSurface(
    modifier = modifier.fillMaxWidth().testTag("glance_weather_card"),
    alphaOverride = glassOpacity.coerceIn(0.35f, 0.92f),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
      // Header Row: City Selector + Pin to Home + Refresh
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier =
            Modifier.weight(1f, fill = false)
              .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
              .clip(FluentPillShape)
              .background(acrylic.primaryText.copy(alpha = 0.08f))
              .clickable(onClick = onOpenCityPicker)
              .padding(horizontal = 12.dp, vertical = 8.dp)
              .testTag("weather_city_selector"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = "Edit city",
            tint = acrylic.accentColor,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = data?.cityName ?: configuredCity,
            style = MaterialTheme.typography.labelLarge,
            color = acrylic.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = null,
            tint = acrylic.secondaryText.copy(alpha = 0.78f),
            modifier = Modifier.size(13.dp),
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onTogglePinToHome,
            modifier = Modifier.testTag("weather_pin_home_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.PushPin,
              contentDescription =
                if (isPinnedToHome) "Remove weather from Home" else "Pin weather to Home",
              tint = if (isPinnedToHome) acrylic.accentColor else acrylic.secondaryText,
              modifier = Modifier.size(19.dp),
            )
          }
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("weather_refresh_button"),
          ) {
            if (weatherState.isLoading) {
              CircularProgressIndicator(
                color = acrylic.accentColor,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh weather",
                tint = acrylic.secondaryText,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      when {
        data != null -> {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier =
                  Modifier.size(56.dp)
                    .clip(CircleShape)
                    .background(iconSpec.tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = iconSpec.icon,
                  contentDescription = data.conditionLabel,
                  tint = iconSpec.tint,
                  modifier = Modifier.size(32.dp),
                )
              }
              Spacer(modifier = Modifier.width(14.dp))
              Column {
                Text(
                  text = "${data.temperatureC.roundToInt()}°",
                  fontFamily = OutfitClockFontFamily,
                  fontSize = 42.sp,
                  fontWeight = FontWeight.Light,
                  color = acrylic.primaryText,
                  lineHeight = 44.sp,
                )
                Text(
                  text = data.conditionLabel,
                  style = MaterialTheme.typography.bodyMedium,
                  color = acrylic.secondaryText,
                  fontWeight = FontWeight.Medium,
                )
              }
            }

            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "H ${data.highC.roundToInt()}°  •  L ${data.lowC.roundToInt()}°",
                style = MaterialTheme.typography.labelLarge,
                color = acrylic.primaryText,
                fontWeight = FontWeight.Medium,
              )
              Spacer(modifier = Modifier.height(4.dp))
              val updatedLabel =
                remember(data.updatedAtMillis) {
                  SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(data.updatedAtMillis))
                }
              Text(
                text = "Updated $updatedLabel",
                style = MaterialTheme.typography.labelSmall,
                color = acrylic.secondaryText,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          HorizontalDivider(color = acrylic.divider)
          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            WeatherMetricItem(
              icon = Icons.Rounded.Thermostat,
              label = "Feels like",
              value = "${data.apparentTempC.roundToInt()}°",
              modifier = Modifier.weight(1f),
            )
            WeatherMetricItem(
              icon = Icons.Rounded.WaterDrop,
              label = "Humidity",
              value = "${data.humidityPercent}%",
              modifier = Modifier.weight(1f),
            )
            WeatherMetricItem(
              icon = Icons.Rounded.Air,
              label = "Wind",
              value = "${data.windSpeedKmh.roundToInt()} km/h",
              modifier = Modifier.weight(1f),
            )
          }
        }

        weatherState.isLoading -> {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            CircularProgressIndicator(
              color = acrylic.accentColor,
              strokeWidth = 2.5.dp,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = "Fetching live weather...",
              style = MaterialTheme.typography.bodyMedium,
              color = acrylic.secondaryText,
            )
          }
        }

        else -> {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(acrylic.primaryText.copy(alpha = 0.06f))
                .clickable(onClick = onRefresh)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Weather unavailable",
                style = MaterialTheme.typography.bodyMedium,
                color = acrylic.primaryText,
                fontWeight = FontWeight.Medium,
              )
              Text(
                text = weatherState.errorMessage ?: "Tap to retry live forecast",
                style = MaterialTheme.typography.labelSmall,
                color = acrylic.secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            TextButton(onClick = onRefresh) { Text("Retry") }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "Weather Card • Shashwat Mishra",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = acrylic.secondaryText.copy(alpha = 0.65f),
      )
    }
  }
}

/**
 * Compact Home Screen Live Weather widget card placed cleanly below the clock.
 */
@Composable
fun CompactHomeWeatherWidget(
  weatherState: WeatherState,
  configuredCity: String,
  glassOpacity: Float,
  onRefresh: () -> Unit,
  onOpenCityPicker: () -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val acrylic = FluentTheme.acrylic
  val data = weatherState.data
  val iconSpec = remember(data?.weatherCode, data?.isDay) {
    resolveWeatherVisual(data?.weatherCode ?: 0, data?.isDay ?: true)
  }

  FluentGlassSurface(
    shape = RoundedCornerShape(22.dp),
    alphaOverride = glassOpacity.coerceIn(0.32f, 0.85f),
    onClick = onOpenCityPicker,
    modifier = modifier.fillMaxWidth().testTag("home_weather_widget"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(46.dp)
            .clip(CircleShape)
            .background(iconSpec.tint.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = iconSpec.icon,
          contentDescription = data?.conditionLabel ?: "Weather",
          tint = iconSpec.tint,
          modifier = Modifier.size(26.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        if (data != null) {
          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = "${data.temperatureC.roundToInt()}°",
              fontFamily = OutfitClockFontFamily,
              fontSize = 26.sp,
              fontWeight = FontWeight.Medium,
              color = acrylic.primaryText,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = data.conditionLabel,
              style = MaterialTheme.typography.bodySmall,
              color = acrylic.secondaryText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(bottom = 3.dp),
            )
          }
          Text(
            text = "${data.cityName}  •  H ${data.highC.roundToInt()}° L ${data.lowC.roundToInt()}°",
            style = MaterialTheme.typography.labelSmall,
            color = acrylic.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        } else {
          Text(
            text = if (weatherState.isLoading) "Loading weather..." else configuredCity,
            style = MaterialTheme.typography.bodyMedium,
            color = acrylic.primaryText,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = weatherState.errorMessage ?: "Tap to choose city",
            style = MaterialTheme.typography.labelSmall,
            color = acrylic.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      IconButton(
        onClick = onRefresh,
        modifier = Modifier.testTag("home_weather_refresh_button"),
      ) {
        if (weatherState.isLoading) {
          CircularProgressIndicator(
            color = acrylic.accentColor,
            strokeWidth = 2.dp,
            modifier = Modifier.size(16.dp),
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Refresh weather",
            tint = acrylic.secondaryText,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      IconButton(
        onClick = onRemove,
        modifier = Modifier.testTag("home_weather_remove_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "Remove weather widget",
          tint = acrylic.secondaryText,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

/**
 * Featured Live Weather widget option shown inside the Home Screen Widget Picker Sheet.
 */
@Composable
fun WeatherWidgetPickerOptionCard(
  weatherState: WeatherState,
  configuredCity: String,
  isAddedOnHome: Boolean,
  onClick: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  val data = weatherState.data
  val iconSpec = remember(data?.weatherCode, data?.isDay) {
    resolveWeatherVisual(data?.weatherCode ?: 0, data?.isDay ?: true)
  }

  FluentGlassSurface(
    shape = RoundedCornerShape(18.dp),
    alphaOverride = 0.56f,
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("widget_picker_builtin_weather"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Live Weather",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = acrylic.primaryText,
            maxLines = 1,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "4 × 1  •  Built by Shashwat Mishra",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = acrylic.secondaryText,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.clip(FluentPillShape)
              .background(
                if (isAddedOnHome) Color(0x284CAF50) else acrylic.accentColor.copy(alpha = 0.16f)
              )
              .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Icon(
            imageVector =
              if (isAddedOnHome) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
            contentDescription = if (isAddedOnHome) "Added on Home" else "Add Live Weather widget",
            tint = if (isAddedOnHome) Color(0xFF4CAF50) else acrylic.accentColor,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (isAddedOnHome) "Remove" else "Add",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isAddedOnHome) Color(0xFF4CAF50) else acrylic.accentColor,
          )
        }
      }

      // Live Preview Banner
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.18f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = iconSpec.icon,
            contentDescription = null,
            tint = iconSpec.tint,
            modifier = Modifier.size(34.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = if (data != null) "${data.temperatureC.roundToInt()}°  ${data.conditionLabel}" else "Live Forecast",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = data?.cityName ?: configuredCity,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.78f),
            )
          }
        }
        Text(
          text = if (data != null) "H ${data.highC.roundToInt()}°  L ${data.lowC.roundToInt()}°" else "Open-Meteo",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.85f),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherCityPickerDialog(
  weatherState: WeatherState,
  currentCity: String,
  onSearchCity: (String) -> Unit,
  onSelectCity: (WeatherCityResult) -> Unit,
  onApplyCityName: (String) -> Unit = {},
  onDismiss: () -> Unit,
) {
  var query by remember { mutableStateOf("") }
  val applyTypedCity = {
    val trimmed = query.trim()
    if (trimmed.length >= 2) {
      val exactOrFirst =
        weatherState.cityResults.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
      if (exactOrFirst != null) {
        onSelectCity(exactOrFirst)
      } else {
        onApplyCityName(trimmed)
      }
      onDismiss()
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Change Weather City") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = query,
          onValueChange = {
            query = it
            if (it.trim().length >= 2) {
              onSearchCity(it)
            }
          },
          label = { Text("Enter city name (Current: $currentCity)") },
          placeholder = { Text("e.g., Amethi, Lucknow, Varanasi") },
          singleLine = true,
          trailingIcon = {
            if (weatherState.isSearchingCities) {
              CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            } else {
              IconButton(onClick = { onSearchCity(query) }) {
                Icon(Icons.Rounded.Search, contentDescription = "Search city")
              }
            }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { applyTypedCity() }),
          modifier = Modifier.fillMaxWidth().testTag("weather_city_search_input"),
        )

        if (query.trim().length >= 2 && weatherState.cityResults.isNotEmpty()) {
          LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp)) {
            items(weatherState.cityResults) { city ->
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      onSelectCity(city)
                      onDismiss()
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  Icons.Rounded.LocationOn,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = city.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                  )
                  if (city.displaySubtitle.isNotBlank()) {
                    Text(
                      text = city.displaySubtitle,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        } else {
          Text(
            text = "Popular cities",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            WeatherRepository.popularCities.forEach { city ->
              val selected = city.name.equals(currentCity, ignoreCase = true)
              Box(
                modifier =
                  Modifier.sizeIn(minHeight = 40.dp)
                    .clip(FluentPillShape)
                    .background(
                      if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                      else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable {
                      onSelectCity(city)
                      onDismiss()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = city.name,
                  style = MaterialTheme.typography.labelMedium,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = { applyTypedCity() },
        enabled = query.trim().length >= 2,
        modifier = Modifier.testTag("weather_city_save_button"),
      ) {
        Text("Update Weather")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun WeatherMetricItem(
  icon: ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  val acrylic = FluentTheme.acrylic
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = acrylic.accentColor,
      modifier = Modifier.size(16.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Column {
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge,
        color = acrylic.primaryText,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = acrylic.secondaryText,
        maxLines = 1,
      )
    }
  }
}

private data class WeatherVisualSpec(
  val icon: ImageVector,
  val tint: Color,
)

private fun resolveWeatherVisual(code: Int, isDay: Boolean): WeatherVisualSpec =
  when (code) {
    0, 1 ->
      if (isDay) WeatherVisualSpec(Icons.Rounded.WbSunny, Color(0xFFFFB74D))
      else WeatherVisualSpec(Icons.Rounded.NightsStay, Color(0xFF9FA8DA))
    2, 3, 45, 48 -> WeatherVisualSpec(Icons.Rounded.Cloud, Color(0xFFB0BEC5))
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 ->
      WeatherVisualSpec(Icons.Rounded.WaterDrop, Color(0xFF4FC3F7))
    71, 73, 75, 77, 85, 86 -> WeatherVisualSpec(Icons.Rounded.AcUnit, Color(0xFFE1F5FE))
    95, 96, 99 -> WeatherVisualSpec(Icons.Rounded.Thunderstorm, Color(0xFFFFD54F))
    else ->
      if (isDay) WeatherVisualSpec(Icons.Rounded.WbSunny, Color(0xFFFFB74D))
      else WeatherVisualSpec(Icons.Rounded.NightsStay, Color(0xFF9FA8DA))
  }
