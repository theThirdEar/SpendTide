package com.spendtide.app.data.repository

import com.spendtide.app.data.local.RecordEntity
import com.spendtide.app.data.local.SpendTideDatabase
import com.spendtide.app.data.local.buildSeededTestDatabase
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryRuleError
import com.spendtide.app.domain.category.CategoryRuleException
import com.spendtide.app.domain.category.CategoryType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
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
class CategoryRepositoryTest {
    private lateinit var database: SpendTideDatabase
    private lateinit var clock: MutableClock
    private lateinit var repository: RoomCategoryRepository

    @Before
    fun setUp() {
        database = buildSeededTestDatabase()
        clock = MutableClock(Instant.parse("2026-12-24T00:00:00Z"))
        repository =
            RoomCategoryRepository(
                database = database,
                categoryDao = database.categoryDao(),
                clock = clock,
            )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createCustomTrimsNameAndUsesNextSortOrder() {
        runBlocking {
            val created = repository.createCustom("  Coffee  ", CategoryType.EXPENSE, "card")

            assertEquals("Coffee", created.name)
            assertEquals(CategoryType.EXPENSE, created.type)
            assertEquals("card", created.iconKey)
            assertEquals(25, created.sortOrder)
            assertNull(created.builtinKey)
            assertNull(created.legacyUniqueName)
            assertFalse(created.isSystem)
            assertNull(created.archivedAt)
            assertEquals(clock.instant(), created.createdAt)
            assertEquals(clock.instant(), created.updatedAt)
            assertEquals(4, UUID.fromString(created.id).version())
            assertEquals(created, repository.getById(created.id))
        }
    }

    @Test
    fun createCustomRejectsBlankOrOverlongNames() {
        runBlocking {
            assertRule(CategoryRuleError.INVALID_NAME) {
                repository.createCustom("", CategoryType.EXPENSE, "food")
            }
            assertRule(CategoryRuleError.INVALID_NAME) {
                repository.createCustom("   ", CategoryType.EXPENSE, "food")
            }
            assertRule(CategoryRuleError.INVALID_NAME) {
                repository.createCustom("😀".repeat(21), CategoryType.EXPENSE, "food")
            }

            val twentyCodePoints = "😀".repeat(20)
            assertEquals(
                twentyCodePoints,
                repository.createCustom(twentyCodePoints, CategoryType.EXPENSE, "food").name,
            )
        }
    }

    @Test
    fun createCustomRejectsBuiltinAliasesCaseInsensitively() {
        runBlocking {
            assertRule(CategoryRuleError.NAME_CONFLICT) {
                repository.createCustom("Dining", CategoryType.EXPENSE, "food")
            }
            assertRule(CategoryRuleError.NAME_CONFLICT) {
                repository.createCustom("dining", CategoryType.EXPENSE, "food")
            }
            assertRule(CategoryRuleError.NAME_CONFLICT) {
                repository.createCustom("餐饮", CategoryType.EXPENSE, "food")
            }

            val incomeDining = repository.createCustom("Dining", CategoryType.INCOME, "food")
            assertEquals(CategoryType.INCOME, incomeDining.type)
        }
    }

    @Test
    fun renameCustomUpdatesNameAndTimestampAndKeepsType() {
        runBlocking {
            val created = repository.createCustom("Coffee", CategoryType.EXPENSE, "food")
            val createdAt = created.createdAt
            clock.current = Instant.parse("2026-12-24T01:00:00Z")

            val renamed = repository.rename(created.id, " 早餐 ")

            assertEquals("早餐", renamed.name)
            assertEquals(CategoryType.EXPENSE, renamed.type)
            assertEquals(created.sortOrder, renamed.sortOrder)
            assertEquals(createdAt, renamed.createdAt)
            assertEquals(clock.instant(), renamed.updatedAt)
            assertRule(CategoryRuleError.NAME_CONFLICT) {
                repository.rename(created.id, "Dining")
            }
            assertRule(CategoryRuleError.INVALID_NAME) {
                repository.rename(created.id, null)
            }
        }
    }

    @Test
    fun renameBuiltinCanOverrideAndResetToLocalizedName() {
        runBlocking {
            val canYin = categoryByKey("CanYin")

            assertEquals("Eating", repository.rename(canYin.id, "Eating").name)
            assertNull(repository.rename(canYin.id, null).name)
            assertEquals(CategoryType.EXPENSE, repository.getById(canYin.id)?.type)
        }
    }

    @Test
    fun archiveProtectsSystemOthersAndAllowsRestore() {
        runBlocking {
            val other = categoryByKey("Other")
            val canYin = categoryByKey("CanYin")

            assertRule(CategoryRuleError.PROTECTED) {
                repository.archive(other.id)
            }

            val archived = repository.archive(canYin.id)
            assertEquals(clock.instant(), archived.archivedAt)
            assertEquals(clock.instant(), archived.updatedAt)
            assertEquals(CategoryType.EXPENSE, archived.type)

            val restored = repository.restore(canYin.id)
            assertNull(restored.archivedAt)
            assertEquals(clock.instant(), restored.updatedAt)
        }
    }

    @Test
    fun archivedBuiltinNameCanBeReusedButRestoreThenConflicts() {
        runBlocking {
            val canYin = categoryByKey("CanYin")
            repository.archive(canYin.id)

            val custom = repository.createCustom("Dining", CategoryType.EXPENSE, "food")
            assertEquals("Dining", custom.name)
            assertRule(CategoryRuleError.NAME_CONFLICT) {
                repository.restore(canYin.id)
            }
        }
    }

    @Test
    fun deleteRejectsBuiltinCategories() {
        runBlocking {
            assertRule(CategoryRuleError.PROTECTED) {
                repository.delete(categoryByKey("Other").id)
            }
            assertRule(CategoryRuleError.PROTECTED) {
                repository.delete(categoryByKey("CanYin").id)
            }
        }
    }

    @Test
    fun deleteRejectsReferencedCustomAndRemovesUnusedCustom() {
        runBlocking {
            val referenced = repository.createCustom("Coffee", CategoryType.EXPENSE, "food")
            insertRecord(referenced)
            assertRule(CategoryRuleError.IN_USE) {
                repository.delete(referenced.id)
            }

            val unused = repository.createCustom("Tea", CategoryType.EXPENSE, "food")
            repository.delete(unused.id)
            assertNull(repository.getById(unused.id))
        }
    }

    @Test
    fun setIconValidatesIconAndUpdatesTimestamp() {
        runBlocking {
            val created = repository.createCustom("Coffee", CategoryType.EXPENSE, "food")
            clock.current = Instant.parse("2026-12-24T01:00:00Z")

            val updated = repository.setIcon(created.id, "card")
            assertEquals("card", updated.iconKey)
            assertEquals(created.createdAt, updated.createdAt)
            assertEquals(clock.instant(), updated.updatedAt)
            assertRule(CategoryRuleError.INVALID_ICON) {
                repository.setIcon(created.id, "not-an-icon")
            }
        }
    }

    @Test
    fun reorderActiveCategoriesUsesProvidedOrderAndLeavesOtherTypesAndArchivedUntouched() {
        runBlocking {
            val archived = categoryByKey("CanYin")
            repository.archive(archived.id)
            val incomeBefore =
                repository
                    .getAll()
                    .filter { it.type == CategoryType.INCOME }
                    .map { it.id to it.sortOrder }
            val activeBefore =
                repository
                    .getAll()
                    .filter { it.type == CategoryType.EXPENSE && it.archivedAt == null }
                    .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            val reversedIds = activeBefore.reversed().map { it.id }
            clock.current = Instant.parse("2026-12-24T02:00:00Z")

            repository.reorder(CategoryType.EXPENSE, reversedIds)

            val activeAfter =
                repository
                    .getAll()
                    .filter { it.type == CategoryType.EXPENSE && it.archivedAt == null }
                    .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            assertEquals(reversedIds, activeAfter.map { it.id })
            assertEquals((0 until activeBefore.size).toList(), activeAfter.map { it.sortOrder })
            assertEquals(archived.sortOrder, repository.getById(archived.id)?.sortOrder)
            assertEquals(
                incomeBefore,
                repository
                    .getAll()
                    .filter { it.type == CategoryType.INCOME }
                    .map { it.id to it.sortOrder },
            )
            assertEquals(clock.instant(), repository.getById(reversedIds.first())?.updatedAt)
        }
    }

    @Test
    fun restoringArchivedCategoryAppendsItAfterReorderedActiveCategories() {
        runBlocking {
            val archived = categoryByKey("CanYin")
            repository.archive(archived.id)
            val active =
                repository
                    .getAll()
                    .filter { it.type == CategoryType.EXPENSE && it.archivedAt == null }
                    .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            val reversedIds = active.reversed().map { it.id }
            repository.reorder(CategoryType.EXPENSE, reversedIds)

            val restored = repository.restore(archived.id)

            assertEquals(active.size, restored.sortOrder)
            val activeAfter =
                repository
                    .getAll()
                    .filter { it.type == CategoryType.EXPENSE && it.archivedAt == null }
                    .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            assertEquals(restored.id, activeAfter.last().id)
        }
    }

    @Test
    fun reorderRejectsMissingDuplicateArchivedOrOtherTypeIds() {
        runBlocking {
            val active =
                repository
                    .getAll()
                    .filter { it.type == CategoryType.EXPENSE && it.archivedAt == null }
                    .map { it.id }
            val income = categoryByKey("XinZi")
            val archived = categoryByKey("CanYin")
            repository.archive(archived.id)

            assertRule(CategoryRuleError.INVALID_ORDER) {
                repository.reorder(CategoryType.EXPENSE, active.dropLast(1))
            }
            assertRule(CategoryRuleError.INVALID_ORDER) {
                repository.reorder(CategoryType.EXPENSE, active + active.first())
            }
            assertRule(CategoryRuleError.INVALID_ORDER) {
                repository.reorder(CategoryType.EXPENSE, active.dropLast(1) + archived.id)
            }
            assertRule(CategoryRuleError.INVALID_ORDER) {
                repository.reorder(CategoryType.EXPENSE, active.dropLast(1) + income.id)
            }
        }
    }

    private suspend fun categoryByKey(key: String): LedgerCategory = repository.getAll().first { it.builtinKey == key }

    private suspend fun insertRecord(category: LedgerCategory) {
        database.recordDao().insert(
            RecordEntity(
                id = UUID.randomUUID().toString(),
                categoryId = category.id,
                type = category.type.name,
                amountMinor = 100L,
                note = "",
                occurredAt = 1_700_000_000_000L,
                createdAt = 1_700_000_000_000L,
                updatedAt = 1_700_000_000_000L,
                externalRef = null,
            ),
        )
    }

    private fun assertRule(
        expected: CategoryRuleError,
        block: suspend () -> Unit,
    ) {
        val error =
            assertThrows(CategoryRuleException::class.java) {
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
