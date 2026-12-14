package com.example.curswork.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class FirebaseSyncService(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : CloudSyncService {

    override suspend fun ensureAuthenticated(): Result<String> = runCatching {
        val currentUser = auth.currentUser ?: auth.signInAnonymously().await().user
        currentUser?.uid ?: throw IllegalStateException("Не вдалося отримати UID користувача Firebase Auth")
    }

    override suspend fun pushRoomsAndPresets(
        homeId: String,
        rooms: List<CloudRoomDto>,
        presets: List<CloudPresetDto>
    ): Result<Unit> = runCatching {
        val uid = ensureAuthenticated().getOrThrow()
        val safeHomeId = sanitizeHomeId(homeId)
        val homeRef = firestore.collection("homes").document(safeHomeId)
        val now = System.currentTimeMillis()

        // Метадані простору синхронізації
        homeRef.set(
            mapOf(
                "lastSyncedByUid" to uid,
                "lastSyncedAtMs" to now
            ),
            SetOptions.merge()
        ).await()

        val batch = firestore.batch()

        rooms.forEach { room ->
            val docId = stableDocId(room.name)
            val docRef = homeRef.collection("rooms").document(docId)
            batch.set(
                docRef,
                mapOf(
                    "name" to room.name,
                    "updatedByUid" to uid,
                    "updatedAtMs" to now
                ),
                SetOptions.merge()
            )
        }

        presets.forEach { preset ->
            val docId = stableDocId(preset.title)
            val docRef = homeRef.collection("presets").document(docId)
            batch.set(
                docRef,
                mapOf(
                    "title" to preset.title,
                    "brightness" to preset.brightness.coerceIn(0, 100),
                    "colorRgb" to preset.colorRgb,
                    "updatedByUid" to uid,
                    "updatedAtMs" to now
                ),
                SetOptions.merge()
            )
        }

        batch.commit().await()
    }

    override suspend fun pullRoomsAndPresets(homeId: String): Result<CloudSyncPayload> = runCatching {
        ensureAuthenticated().getOrThrow()
        val safeHomeId = sanitizeHomeId(homeId)
        val homeRef = firestore.collection("homes").document(safeHomeId)

        val roomsSnap = homeRef.collection("rooms").get().await()
        val presetsSnap = homeRef.collection("presets").get().await()

        val rooms = roomsSnap.documents.mapNotNull { doc ->
            val name = doc.getString("name")?.trim().orEmpty()
            if (name.isBlank()) null else CloudRoomDto(
                name = name,
                updatedByUid = doc.getString("updatedByUid").orEmpty(),
                updatedAtMs = doc.getLong("updatedAtMs") ?: 0L
            )
        }

        val presets = presetsSnap.documents.mapNotNull { doc ->
            val title = doc.getString("title")?.trim().orEmpty()
            if (title.isBlank()) null else CloudPresetDto(
                title = title,
                brightness = (doc.getLong("brightness") ?: 80L).toInt().coerceIn(0, 100),
                colorRgb = (doc.getLong("colorRgb") ?: -1L).toInt(),
                updatedByUid = doc.getString("updatedByUid").orEmpty(),
                updatedAtMs = doc.getLong("updatedAtMs") ?: 0L
            )
        }

        CloudSyncPayload(rooms = rooms, presets = presets)
    }

    private fun sanitizeHomeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "-")
        return cleaned.ifBlank { "smart-home-01" }
    }

    private fun stableDocId(key: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(key.trim().lowercase().toByteArray(Charsets.UTF_8))
        return bytes.take(12).joinToString("") { "%02x".format(it) }
    }
}