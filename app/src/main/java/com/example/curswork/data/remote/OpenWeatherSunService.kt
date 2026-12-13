package com.example.curswork.data.remote

import com.example.curswork.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class OpenWeatherSunService(
    private val apiKey: String = BuildConfig.OPENWEATHER_API_KEY
) : SunScheduleService {

    override suspend fun getSunSchedule(city: String): Result<SunSchedule> = withContext(Dispatchers.IO) {
        try {
            if (apiKey.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("API-ключ не задано. Додайте OPENWEATHER_API_KEY у local.properties")
                )
            }

            val encodedCity = URLEncoder.encode(city.trim(), "UTF-8")
            val endpoint = "https://api.openweathermap.org/data/2.5/weather?q=$encodedCity&appid=$apiKey&units=metric"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
            }

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                val errorText = connection.errorStream?.bufferedReader()?.readText().orEmpty()
                val message = when (responseCode) {
                    401 -> "Помилка 401: ключ ще активується або вказано невірно"
                    404 -> "Місто «$city» не знайдено"
                    else -> "Помилка сервера OpenWeatherMap (код $responseCode): $errorText"
                }
                return@withContext Result.failure(RuntimeException(message))
            }

            val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()

            val schedule = parseWeatherJson(responseBody)
            Result.success(schedule)
        } catch (e: Exception) {
            Result.failure(RuntimeException("Помилка мережі: ${e.localizedMessage ?: "немає з'єднання"}"))
        }
    }

    internal fun parseWeatherJson(
        jsonString: String,
        currentEpochSec: Long = System.currentTimeMillis() / 1000L
    ): SunSchedule {
        val cityName = Regex(""""name"\s*:\s*"([^"]+)"""")
            .find(jsonString)?.groupValues?.get(1) ?: "Kyiv"
        val timezoneOffsetSec = Regex(""""timezone"\s*:\s*(-?\d+)""")
            .find(jsonString)?.groupValues?.get(1)?.toIntOrNull() ?: 7200
        val sunriseSec = Regex(""""sunrise"\s*:\s*(\d+)""")
            .find(jsonString)?.groupValues?.get(1)?.toLongOrNull()
            ?: throw IllegalArgumentException("Відсутнє поле sunrise у відповіді API")
        val sunsetSec = Regex(""""sunset"\s*:\s*(\d+)""")
            .find(jsonString)?.groupValues?.get(1)?.toLongOrNull()
            ?: throw IllegalArgumentException("Відсутнє поле sunset у відповіді API")

        val isNight = currentEpochSec >= sunsetSec || currentEpochSec < sunriseSec

        return SunSchedule(
            cityName = cityName,
            sunriseTimeFormatted = formatUnixTime(sunriseSec, timezoneOffsetSec),
            sunsetTimeFormatted = formatUnixTime(sunsetSec, timezoneOffsetSec),
            sunriseTimestampSec = sunriseSec,
            sunsetTimestampSec = sunsetSec,
            isNightNow = isNight
        )
    }

    private fun formatUnixTime(epochSeconds: Long, timezoneOffsetSec: Int): String {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        val offsetHours = timezoneOffsetSec / 3600
        val sign = if (offsetHours >= 0) "+" else "-"
        val absHours = kotlin.math.abs(offsetHours)
        formatter.timeZone = TimeZone.getTimeZone(String.format(Locale.US, "GMT%s%02d:00", sign, absHours))
        return formatter.format(Date(epochSeconds * 1000L))
    }
}