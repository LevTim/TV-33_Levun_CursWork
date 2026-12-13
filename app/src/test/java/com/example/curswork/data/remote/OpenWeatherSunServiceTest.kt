package com.example.curswork.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenWeatherSunServiceTest {

    private val sampleOpenWeatherResponse = """
        {
          "sys": {
            "country": "UA",
            "sunrise": 1700027400,
            "sunset": 1700059800
          },
          "timezone": 7200,
          "name": "Kyiv"
        }
    """.trimIndent()

    @Test
    fun parseWeatherJson_detectsDaytimeBeforeSunset() {
        val service = OpenWeatherSunService(apiKey = "test_key")
        val middayTimestamp = 1700042400L // Час між сходом і заходом сонця

        val schedule = service.parseWeatherJson(sampleOpenWeatherResponse, currentEpochSec = middayTimestamp)

        assertEquals("Kyiv", schedule.cityName)
        assertEquals("07:50", schedule.sunriseTimeFormatted)
        assertEquals("16:50", schedule.sunsetTimeFormatted)
        assertFalse(schedule.isNightNow)
    }

    @Test
    fun parseWeatherJson_detectsNighttimeAfterSunset() {
        val service = OpenWeatherSunService(apiKey = "test_key")
        val eveningTimestamp = 1700065000L // Час після заходу сонця

        val schedule = service.parseWeatherJson(sampleOpenWeatherResponse, currentEpochSec = eveningTimestamp)

        assertTrue(schedule.isNightNow)
    }
}