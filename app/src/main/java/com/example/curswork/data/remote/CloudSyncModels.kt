package com.example.curswork.data.remote

data class CloudRoomDto(
    val name: String = "",
    val updatedByUid: String = "",
    val updatedAtMs: Long = 0L
)

data class CloudPresetDto(
    val title: String = "",
    val brightness: Int = 80,
    val colorRgb: Int = -1,
    val updatedByUid: String = "",
    val updatedAtMs: Long = 0L
)

data class CloudSyncPayload(
    val rooms: List<CloudRoomDto>,
    val presets: List<CloudPresetDto>
)

data class CloudSyncResult(
    val uid: String,
    val uploadedRooms: Int,
    val uploadedPresets: Int,
    val downloadedRooms: Int,
    val downloadedPresets: Int
)