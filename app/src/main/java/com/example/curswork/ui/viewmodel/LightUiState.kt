package com.example.curswork.ui.viewmodel

import com.example.curswork.data.local.entity.DeviceEntity
import com.example.curswork.data.local.entity.PresetEntity
import com.example.curswork.data.local.entity.RoomEntity
import com.example.curswork.data.remote.SunSchedule

data class LightUiState(
    val rooms: List<RoomEntity> = emptyList(),
    val devices: List<DeviceEntity> = emptyList(),
    val presets: List<PresetEntity> = emptyList(),
    val selectedDeviceId: String? = null,
    val searchQuery: String = "",
    // Стан таймера
    val timerDurationMinutes: Int = 15,
    val timerRemainingSeconds: Int = 15 * 60,
    val isTimerRunning: Boolean = false,
    val timerTargetDeviceId: String? = null,
    // Стан сервісу сходу/заходу сонця (OpenWeatherMap API)
    val cityName: String = "Kyiv",
    val sunSchedule: SunSchedule? = null,
    val isAutoSunsetEnabled: Boolean = false,
    val isLoadingSunSchedule: Boolean = false,
    val sunScheduleError: String? = null,
    val sunsetAutomationStatus: String? = null,
    // Стан хмарної синхронізації Firebase (Cloud Firestore + Auth)
    val cloudHomeId: String = "smart-home-01",
    val cloudUserUid: String? = null,
    val isCloudSyncing: Boolean = false,
    val cloudSyncStatus: String? = null,
    val cloudSyncError: String? = null,
    // Індикатор синхронізації HAL
    val isSyncingHardware: Boolean = false
) {
    val selectedDevice: DeviceEntity?
        get() = devices.find { it.id == selectedDeviceId } ?: devices.firstOrNull()

    val timerTargetDevice: DeviceEntity?
        get() = devices.find { it.id == timerTargetDeviceId } ?: selectedDevice
}