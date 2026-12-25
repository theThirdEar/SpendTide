package com.spendtide.app.smoke

import androidx.room.Room
import com.spendtide.app.SpendTideApplication
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ToolchainSmokeTest {
    @Test
    fun hiltApplicationStarts() {
        val application = RuntimeEnvironment.getApplication()
        assertTrue(application is SpendTideApplication)
    }

    @Test
    fun roomKspProvidesWorkingImplementation() {
        val database =
            Room
                .inMemoryDatabaseBuilder(
                    RuntimeEnvironment.getApplication(),
                    RoomSmokeDatabase::class.java,
                ).allowMainThreadQueries()
                .build()
        try {
            database.smokeDao().insert(RoomSmokeRecord(id = 1L, amountMinor = 1234L))
            val stored = database.smokeDao().find(id = 1L)
            assertEquals(1234L, stored?.amountMinor)
        } finally {
            database.close()
        }
    }

    @Test
    fun serializationCompilerPluginWorks() {
        val payload = SerializationSmoke(note = "smoke", amountMinor = 1234L)
        val encoded = Json.encodeToString(payload)
        val decoded = Json.decodeFromString<SerializationSmoke>(encoded)
        assertEquals(payload, decoded)
    }
}
