package com.example.curswork.data.remote

data class SunSchedule(
    val cityName: String,
    val sunriseTimeFormatted: String,
    val sunsetTimeFormatted: String,
    val sunriseTimestampSec: Long,
    val sunsetTimestampSec: Long,
    val isNightNow: Boolean
)