package com.recordvoice.app.data.backup

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests the backup manifest (JSON) round-trip without Android dependencies. */
class BackupSerializationTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun `backup data roundtrip`() {
        val original = BackupManager.BackupData(
            version = 1,
            exportedAt = 1_733_462_400_000L,
            recordings = listOf(
                BackupManager.BackupRecording(
                    title = "جلسه",
                    description = "توضیحات",
                    category = "meeting",
                    fileName = "rec_1.m4a",
                    durationMs = 5_000,
                    sizeBytes = 1024,
                    createdAt = 1_733_462_400_000L,
                    updatedAt = 1_733_462_400_000L,
                    favorite = true
                )
            )
        )
        val encoded = json.encodeToString(BackupManager.BackupData.serializer(), original)
        val decoded = json.decodeFromString(BackupManager.BackupData.serializer(), encoded)
        assertEquals(original, decoded)
        assertTrue(encoded.contains("recordings"))
    }

    @Test
    fun `empty backup roundtrip`() {
        val original = BackupManager.BackupData(
            version = 1,
            exportedAt = 1L,
            recordings = emptyList()
        )
        val encoded = json.encodeToString(BackupManager.BackupData.serializer(), original)
        val decoded = json.decodeFromString(BackupManager.BackupData.serializer(), encoded)
        assertEquals(original, decoded)
    }
}
