package com.spendtide.app.data.repository

import com.spendtide.app.data.local.RecordEntity
import com.spendtide.app.data.local.SpendTideDatabase
import com.spendtide.app.data.local.buildSeededTestDatabase
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.record.RecordRuleError
import com.spendtide.app.domain.record.RecordRuleException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class RecordRepositoryTest {
    private lateinit var database: SpendTideDatabase
    private lateinit var clock: MutableClock
    private lateinit var repository: RoomRecordRepository

    @Before
    fun setUp() {
        database = buildSeededTestDatabase()
        clock = MutableClock(Instant.parse("2026-12-24T00:00:00Z"))
        repository =
            RoomRecordRepository(
                database = database,
                categoryDao = database.categoryDao(),
                recordDao = database.recordDao(),
                recordQueryDao = database.recordQueryDao(),
                clock = clock,
            )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createUsesCategoryTypeAndSetsTimestamps() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            val occurredAt = Instant.parse("2026-12-20T12:30:00Z")

            val created =
                repository.create(
                    categoryId = canYin.id,
                    amountMinor = 12345L,
                    note = "午饭",
                    occurredAt = occurredAt,
                )

            assertEquals(canYin.id, created.categoryId)
            assertEquals(CategoryType.EXPENSE, created.type)
            assertEquals(12345L, created.amountMinor)
            assertEquals("午饭", created.note)
            assertEquals(occurredAt, created.occurredAt)
            assertEquals(clock.instant(), created.createdAt)
            assertEquals(clock.instant(), created.updatedAt)
            assertEquals(4, UUID.fromString(created.id).version())
            assertNull(created.externalRef)
            assertEquals(created, repository.getById(created.id))
        }
    }

    @Test
    fun createRejectsInvalidAmountNoteAndTime() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            val occurredAt = Instant.parse("2026-12-20T12:30:00Z")

            assertRule(RecordRuleError.INVALID_AMOUNT) {
                repository.create(canYin.id, 0L, "", occurredAt)
            }
            assertRule(RecordRuleError.INVALID_AMOUNT) {
                repository.create(canYin.id, 10_000_000_000L, "", occurredAt)
            }
            assertRule(RecordRuleError.INVALID_NOTE) {
                repository.create(canYin.id, 1L, "a".repeat(201), occurredAt)
            }
            assertRule(RecordRuleError.INVALID_TIME) {
                repository.create(canYin.id, 1L, "", Instant.parse("1969-12-31T23:59:59Z"))
            }
            assertRule(RecordRuleError.INVALID_TIME) {
                repository.create(canYin.id, 1L, "", Instant.parse("2101-01-01T00:00:00Z"))
            }

            val boundary = repository.create(canYin.id, 1L, "a".repeat(200), occurredAt)
            assertEquals(200, boundary.note.length)
        }
    }

    @Test
    fun createRejectsMissingCategory() {
        runBlocking {
            assertRule(RecordRuleError.CATEGORY_NOT_FOUND) {
                repository.create(
                    categoryId = "ffffffff-ffff-4fff-8fff-ffffffffffff",
                    amountMinor = 100L,
                    note = "",
                    occurredAt = Instant.parse("2026-12-20T12:30:00Z"),
                )
            }
        }
    }

    @Test
    fun updateChangesFieldsAndTypeButPreservesIdentity() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            val xinZi = categoryByKey("XinZi")
            val created =
                repository.create(
                    categoryId = canYin.id,
                    amountMinor = 100L,
                    note = "old",
                    occurredAt = Instant.parse("2026-12-20T12:30:00Z"),
                )
            val createdAt = created.createdAt
            clock.current = Instant.parse("2026-12-24T01:00:00Z")
            val newTime = Instant.parse("2026-12-21T08:00:00Z")

            val updated =
                repository.update(
                    id = created.id,
                    categoryId = xinZi.id,
                    amountMinor = 5000L,
                    note = "new",
                    occurredAt = newTime,
                )

            assertEquals(created.id, updated.id)
            assertEquals(xinZi.id, updated.categoryId)
            assertEquals(CategoryType.INCOME, updated.type)
            assertEquals(5000L, updated.amountMinor)
            assertEquals("new", updated.note)
            assertEquals(newTime, updated.occurredAt)
            assertEquals(createdAt, updated.createdAt)
            assertEquals(clock.instant(), updated.updatedAt)
        }
    }

    @Test
    fun updateMissingRecordIsRejected() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            assertRule(RecordRuleError.NOT_FOUND) {
                repository.update(
                    id = "eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee",
                    categoryId = canYin.id,
                    amountMinor = 100L,
                    note = "",
                    occurredAt = Instant.parse("2026-12-20T12:30:00Z"),
                )
            }
        }
    }

    @Test
    fun deleteRemovesRecord() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            val created =
                repository.create(
                    categoryId = canYin.id,
                    amountMinor = 100L,
                    note = "",
                    occurredAt = Instant.parse("2026-12-20T12:30:00Z"),
                )

            repository.delete(created.id)

            assertNull(repository.getById(created.id))
        }
    }

    @Test
    fun restoreReinsertsTheExactDeletedRecordIncludingIdentityAndExternalRef() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            val raw =
                RecordEntity(
                    id = "66666666-6666-4666-8666-666666666662",
                    categoryId = canYin.id,
                    type = "EXPENSE",
                    amountMinor = 1_234L,
                    note = "restored",
                    occurredAt = 1_700_000_000_000L,
                    createdAt = 1_700_000_001_000L,
                    updatedAt = 1_700_000_002_000L,
                    externalRef = "external-restore",
                )
            database.recordDao().insert(raw)
            val original = requireNotNull(repository.getById(raw.id))

            repository.delete(raw.id)
            assertNull(repository.getById(raw.id))

            repository.restore(original)

            assertEquals(original, repository.getById(raw.id))
            assertEquals(listOf(raw.id), repository.observeAll().first().map { it.id })
        }
    }

    @Test
    fun restoreRejectsAMissingCategory() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            val created = repository.create(canYin.id, 100L, "restore", Instant.parse("2026-12-20T12:30:00Z"))
            repository.delete(created.id)

            assertRule(RecordRuleError.CATEGORY_NOT_FOUND) {
                repository.restore(created.copy(categoryId = "ffffffff-ffff-4fff-8fff-ffffffffffff"))
            }
            assertNull(repository.getById(created.id))
        }
    }

    @Test
    fun reportsExistingRecordsWithStoredValues() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            val raw =
                RecordEntity(
                    id = "66666666-6666-4666-8666-666666666661",
                    categoryId = canYin.id,
                    type = "EXPENSE",
                    amountMinor = 700L,
                    note = "raw",
                    occurredAt = 1_700_000_000_000L,
                    createdAt = 1_700_000_001_000L,
                    updatedAt = 1_700_000_002_000L,
                    externalRef = "external-1",
                )
            database.recordDao().insert(raw)

            val stored = repository.getById(raw.id)

            assertEquals("external-1", stored?.externalRef)
            assertEquals(Instant.ofEpochMilli(raw.occurredAt), stored?.occurredAt)
            assertEquals(1, repository.getAll().size)
        }
    }

    @Test
    fun observeBetweenUsesAHalfOpenRangeAndNewestFirstOrder() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            val start = Instant.parse("2026-12-01T00:00:00Z")
            val end = Instant.parse("2026-12-02T00:00:00Z")
            val atStart = repository.create(canYin.id, 1L, "start", start)
            val inside = repository.create(canYin.id, 2L, "inside", start.plusSeconds(3_600))
            repository.create(canYin.id, 3L, "end", end)

            val records = repository.observeBetween(start, end).first()

            assertEquals(listOf(inside.id, atStart.id), records.map { it.id })
        }
    }

    @Test
    fun observeByIdReflectsCreationAndDeletion() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            val created =
                repository.create(
                    canYin.id,
                    1_234L,
                    "lunch",
                    Instant.parse("2026-12-20T12:00:00Z"),
                )

            assertEquals(created, repository.observeById(created.id).first())

            repository.delete(created.id)

            assertNull(repository.observeById(created.id).first())
        }
    }

    @Test
    fun searchTreatsLikeWildcardsLiterallyAndMatchesCaseInsensitively() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            val coffee = repository.create(canYin.id, 1L, "Coffee time", Instant.parse("2026-12-20T12:00:00Z"))
            val percent = repository.create(canYin.id, 2L, "100% discount", Instant.parse("2026-12-21T12:00:00Z"))
            repository.create(canYin.id, 3L, "100 discount", Instant.parse("2026-12-22T12:00:00Z"))
            val underscore = repository.create(canYin.id, 4L, "a_b", Instant.parse("2026-12-23T12:00:00Z"))
            repository.create(canYin.id, 5L, "axb", Instant.parse("2026-12-24T12:00:00Z"))

            assertEquals(listOf(coffee.id), repository.search("COFFEE", emptySet()).first().map { it.id })
            assertEquals(listOf(percent.id), repository.search("100%", emptySet()).first().map { it.id })
            assertEquals(listOf(underscore.id), repository.search("a_b", emptySet()).first().map { it.id })
        }
    }

    @Test
    fun searchMatchesAllRecordsInMatchingCategoriesAndBlankQueryMatchesNothing() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            val xinZi = categoryByKey("XinZi")
            repository.create(canYin.id, 100L, "lunch", Instant.parse("2026-12-20T12:00:00Z"))
            val salary = repository.create(xinZi.id, 200L, "", Instant.parse("2026-12-21T12:00:00Z"))

            val byCategory = repository.search("no-note-match", setOf(xinZi.id)).first()

            assertEquals(listOf(salary.id), byCategory.map { it.id })
            assertEquals(emptyList<String>(), repository.search("", setOf(xinZi.id)).first().map { it.id })
        }
    }

    private suspend fun categoryByKey(key: String) = database.categoryDao().getAll().first { it.builtinKey == key }

    private fun assertRule(
        expected: RecordRuleError,
        block: suspend () -> Unit,
    ) {
        val error =
            assertThrows(RecordRuleException::class.java) {
                runBlocking { block() }
            }
        assertEquals(expected, error.rule)
    }

    private class MutableClock(
        var current: Instant,
    ) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this

        override fun instant(): Instant = current
    }
}
