package com.example.curswork.data.remote

interface SunScheduleService {
    suspend fun getSunSchedule(city: String): Result<SunSchedule>
}