package com.example.data.repository

import com.example.data.model.WeatherCityResult
import com.example.data.model.WeatherData
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Keyless live weather engine powered by Open-Meteo HTTPS APIs.
 * Designed and developed by Shashwat Mishra.
 */
object WeatherRepository {

  val popularCities: List<WeatherCityResult> =
    listOf(
      WeatherCityResult("New Delhi", "Delhi", "India", 28.6139, 77.2090),
      WeatherCityResult("Mumbai", "Maharashtra", "India", 19.0760, 72.8777),
      WeatherCityResult("Varanasi", "Uttar Pradesh", "India", 25.3176, 82.9739),
      WeatherCityResult("Lucknow", "Uttar Pradesh", "India", 26.8467, 80.9462),
      WeatherCityResult("Bengaluru", "Karnataka", "India", 12.9716, 77.5946),
      WeatherCityResult("Kolkata", "West Bengal", "India", 22.5726, 88.3639),
    )

  suspend fun fetchCurrentWeather(
    cityName: String,
    latitude: Double,
    longitude: Double,
    region: String = "",
  ): Result<WeatherData> =
    withContext(Dispatchers.IO) {
      runCatching {
        val urlString =
          "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latitude&longitude=$longitude" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
            "&daily=temperature_2m_max,temperature_2m_min" +
            "&timezone=auto"
        val raw = httpGet(urlString)
        val root = JSONObject(raw)
        val current = root.getJSONObject("current")
        val daily = root.optJSONObject("daily")
        val maxArr = daily?.optJSONArray("temperature_2m_max")
        val minArr = daily?.optJSONArray("temperature_2m_min")

        val temp = current.optDouble("temperature_2m", 0.0)
        val feelsLike = current.optDouble("apparent_temperature", temp)
        val humidity = current.optInt("relative_humidity_2m", 0)
        val wind = current.optDouble("wind_speed_10m", 0.0)
        val code = current.optInt("weather_code", 0)
        val isDay = current.optInt("is_day", 1) == 1
        val high = if (maxArr != null && maxArr.length() > 0) maxArr.optDouble(0, temp) else temp
        val low = if (minArr != null && minArr.length() > 0) minArr.optDouble(0, temp) else temp

        WeatherData(
          cityName = cityName,
          region = region,
          temperatureC = temp,
          apparentTempC = feelsLike,
          humidityPercent = humidity,
          windSpeedKmh = wind,
          weatherCode = code,
          conditionLabel = mapWmoCodeToLabel(code, isDay),
          isDay = isDay,
          highC = high,
          lowC = low,
          updatedAtMillis = System.currentTimeMillis(),
        )
      }
    }

  suspend fun searchCities(query: String): Result<List<WeatherCityResult>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@runCatching emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val urlString =
          "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=5&language=en&format=json"
        val raw = httpGet(urlString)
        val root = JSONObject(raw)
        val results = root.optJSONArray("results") ?: return@runCatching emptyList()
        buildList(results.length()) {
          for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            val name = obj.optString("name")
            if (name.isBlank()) continue
            add(
              WeatherCityResult(
                name = name,
                region = obj.optString("admin1"),
                country = obj.optString("country"),
                latitude = obj.optDouble("latitude", 0.0),
                longitude = obj.optDouble("longitude", 0.0),
              )
            )
          }
        }
      }
    }

  fun mapWmoCodeToLabel(code: Int, isDay: Boolean): String =
    when (code) {
      0 -> if (isDay) "Clear sky" else "Clear night"
      1 -> if (isDay) "Mostly sunny" else "Mostly clear"
      2 -> "Partly cloudy"
      3 -> "Overcast"
      45, 48 -> "Foggy"
      51, 53, 55 -> "Light drizzle"
      56, 57 -> "Freezing drizzle"
      61, 63 -> "Rain"
      65 -> "Heavy rain"
      66, 67 -> "Freezing rain"
      71, 73, 75, 77 -> "Snowfall"
      80, 81 -> "Rain showers"
      82 -> "Heavy showers"
      85, 86 -> "Snow showers"
      95, 96, 99 -> "Thunderstorm"
      else -> "Live weather"
    }

  private fun httpGet(urlString: String): String {
    val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      connectTimeout = 8_000
      readTimeout = 8_000
      setRequestProperty("Accept", "application/json")
      setRequestProperty("User-Agent", "ShashwatLauncher/1.0")
    }
    return try {
      val code = connection.responseCode
      if (code !in 200..299) {
        error("Weather service unavailable (HTTP $code)")
      }
      BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { it.readText() }
    } finally {
      connection.disconnect()
    }
  }
}
