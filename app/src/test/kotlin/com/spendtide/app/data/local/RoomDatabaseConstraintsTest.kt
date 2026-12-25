package com.spendtide.app.data.local

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomDatabaseConstraintsTest {
    private lateinit var database: SpendTideDatabase

    @Before
    fun setUp() {
        database = buildSeededTestDatabase()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun duplicateBuiltinKeyIsRejected() =
        runBlocking {
            val existing = database.categoryDao().getAll().first()
            val duplicate = existing.copy(id = "11111111-1111-4111-8111-111111111111")

            assertThrows(SQLiteConstraintException::class.java) {
                runBlocking { database.categoryDao().insert(duplicate) }
            }
            Unit
        }

    @Test
    fun duplicateLegacyUniqueNameIsRejected() =
        runBlocking {
            val existing = database.categoryDao().getAll().first { it.builtinKey == "CanYin" }
            val duplicate =
                existing.copy(
                    id = "22222222-2222-4222-8222-222222222222",
                    builtinKey = null,
                    name = "另一个餐饮",
                )

            assertThrows(SQLiteConstraintException::class.java) {
                runBlocking { database.categoryDao().insert(duplicate) }
            }
            Unit
        }

    @Test
    fun duplicateRecordExternalRefIsRejected() =
        runBlocking {
            val category = database.categoryDao().getAll().first { it.builtinKey == "CanYin" }
            val first =
                sampleRecord(
                    id = "33333333-3333-4333-8333-333333333331",
                    categoryId = category.id,
                    externalRef = "duplicate-ref",
                )
            val second = first.copy(id = "33333333-3333-4333-8333-333333333332")
            database.recordDao().insert(first)

            assertThrows(SQLiteConstraintException::class.java) {
                runBlocking { database.recordDao().insert(second) }
            }
            Unit
        }

    @Test
    fun referencedCategoryCannotBeDeletedDirectly() =
        runBlocking {
            val category = database.categoryDao().getAll().first { it.builtinKey == "CanYin" }
            val record =
                sampleRecord(
                    id = "44444444-4444-4444-8444-444444444441",
                    categoryId = category.id,
                    externalRef = null,
                )
            database.recordDao().insert(record)

            assertThrows(SQLiteConstraintException::class.java) {
                runBlocking { database.categoryDao().delete(category) }
            }
            Unit
        }

    @Test
    fun recordCannotReferenceMissingCategory() {
        val record =
            sampleRecord(
                id = "55555555-5555-4555-8555-555555555551",
                categoryId = "ffffffff-ffff-4fff-8fff-ffffffffffff",
                externalRef = null,
            )

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { database.recordDao().insert(record) }
        }
    }

    private fun sampleRecord(
        id: String,
        categoryId: String,
        externalRef: String?,
    ): RecordEntity =
        RecordEntity(
            id = id,
            categoryId = categoryId,
            type = "EXPENSE",
            amountMinor = 100L,
            note = "",
            occurredAt = 1_700_000_000_000L,
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_000_000_000L,
            externalRef = externalRef,
        )
}
