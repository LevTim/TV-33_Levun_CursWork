package com.example.curswork.data.repository

import com.example.curswork.data.hal.SimulatedLightDriver
import com.example.curswork.data.local.dao.DeviceDao
import com.example.curswork.data.local.dao.PresetDao
import com.example.curswork.data.local.dao.RoomDao
import com.example.curswork.data.local.entity.DeviceEntity
import com.example.curswork.data.local.entity.PresetEntity
import com.example.curswork.data.local.entity.RoomEntity
import com.example.curswork.data.remote.CloudPresetDto
import com.example.curswork.data.remote.CloudRoomDto
import com.example.curswork.data.remote.CloudSyncPayload
import com.example.curswork.data.remote.CloudSyncService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudSyncRepositoryTest {

    private class InMemoryRoomDao(initial: List<RoomEntity>) : RoomDao {
        private val flow = MutableStateFlow(initial)
        override fun getAllRooms(): Flow<List<RoomEntity>> = flow
        override suspend fun insertRoom(room: RoomEntity): Long {
            val nextId = (flow.value.maxOfOrNull { it.id } ?: 0) + 1
            flow.value = flow.value + room.copy(id = nextId)
            return nextId.toLong()
        }
        override suspend fun deleteRoom(room: RoomEntity) {
            flow.value = flow.value.filterNot { it.id == room.id }
        }
    }

    private class InMemoryPresetDao(initial: List<PresetEntity>) : PresetDao {
        private val flow = MutableStateFlow(initial)
        override fun getAllPresets(): Flow<List<PresetEntity>> = flow
        override suspend fun insertPreset(preset: PresetEntity) {
            val nextId = (flow.value.maxOfOrNull { it.id } ?: 0) + 1
            flow.value = flow.value + preset.copy(id = nextId)
        }
        override suspend fun deletePreset(preset: PresetEntity) {
            flow.value = flow.value.filterNot { it.id == preset.id }
        }
    }

    private class EmptyDeviceDao : DeviceDao {
        private val flow = MutableStateFlow<List<DeviceEntity>>(emptyList())
        override fun getAllDevices(): Flow<List<DeviceEntity>> = flow
        override suspend fun getDevicesByRoomId(roomId: Int): List<DeviceEntity> = emptyList()
        override suspend fun insertDevice(device: DeviceEntity) {}
        override suspend fun deleteDevice(device: DeviceEntity) {}
        override suspend fun updateDevicePower(deviceId: String, isOn: Boolean) {}
        override suspend fun updateRoomDevicesPower(roomId: Int, isOn: Boolean) {}
        override suspend fun updateDeviceBrightness(deviceId: String, newLevel: Int) {}
        override suspend fun updateDeviceColor(deviceId: String, colorRgb: Int) {}
    }

    private class FakeCloudSyncService(
        private val remoteRooms: List<CloudRoomDto>,
        private val remotePresets: List<CloudPresetDto>
    ) : CloudSyncService {
        var pushedRooms: List<CloudRoomDto> = emptyList()
        var pushedPresets: List<CloudPresetDto> = emptyList()

        override suspend fun ensureAuthenticated(): Result<String> = Result.success("test-uid-123")

        override suspend fun pushRoomsAndPresets(
            homeId: String,
            rooms: List<CloudRoomDto>,
            presets: List<CloudPresetDto>
        ): Result<Unit> {
            pushedRooms = rooms
            pushedPresets = presets
            return Result.success(Unit)
        }

        override suspend fun pullRoomsAndPresets(homeId: String): Result<CloudSyncPayload> =
            Result.success(CloudSyncPayload(remoteRooms, remotePresets))
    }

    @Test
    fun syncRoomsAndPresetsWithCloud_mergesRemoteWithoutDuplicatesAndPushesBack() = runBlocking {
        val roomDao = InMemoryRoomDao(listOf(RoomEntity(id = 1, name = "Вітальня")))
        val presetDao = InMemoryPresetDao(
            listOf(PresetEntity(id = 1, title = "Нічне читання", brightness = 25, colorRgb = -1))
        )
        val fakeCloud = FakeCloudSyncService(
            remoteRooms = listOf(CloudRoomDto(name = "Вітальня"), CloudRoomDto(name = "Кухня")),
            remotePresets = listOf(CloudPresetDto(title = "Вечірка", brightness = 90, colorRgb = -65281))
        )
        val repository = LightRepository(
            driver = SimulatedLightDriver(mockDelayMs = 1L),
            deviceDao = EmptyDeviceDao(),
            roomDao = roomDao,
            presetDao = presetDao,
            cloudSyncService = fakeCloud
        )

        val result = repository.syncRoomsAndPresetsWithCloud("smart-home-01")

        assertTrue(result.isSuccess)
        val sync = result.getOrThrow()
        assertEquals(1, sync.downloadedRooms)
        assertEquals(1, sync.downloadedPresets)
        assertEquals(2, roomDao.getAllRooms().first().size)
        assertEquals(2, presetDao.getAllPresets().first().size)
        assertEquals(2, fakeCloud.pushedRooms.size)
        assertEquals(2, fakeCloud.pushedPresets.size)
    }
}