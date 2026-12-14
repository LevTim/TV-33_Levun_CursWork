package com.example.curswork.data.remote

interface CloudSyncService {
    suspend fun ensureAuthenticated(): Result<String>
    suspend fun pushRoomsAndPresets(
        homeId: String,
        rooms: List<CloudRoomDto>,
        presets: List<CloudPresetDto>
    ): Result<Unit>
    suspend fun pullRoomsAndPresets(homeId: String): Result<CloudSyncPayload>
}