package com.spendtide.app.data.backup

import android.database.sqlite.SQLiteConstraintException
import com.spendtide.app.contract.V1BackupOptions
import com.spendtide.app.contract.VALID_CUSTOM_CATEGORY_ID
import com.spendtide.app.contract.fixtureBytes
import com.spendtide.app.contract.ready
import com.spendtide.app.contract.rejected
import com.spendtide.app.contract.v1BackupJson
import com.spendtide.app.data.local.RecordEntity
import com.spendtide.app.data.local.SpendTideDatabase
import com.spendtide.app.data.local.buildSeededTestDatabase
import com.spendtide.app.data.repository.RoomCategoryRepository
import com.spendtide.app.domain.backup.BackupLimits
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.BudgetApplyStatus
import com.spendtide.app.domain.backup.CategoryField
import com.spendtide.app.domain.backup.ImportFailureCode
import com.spendtide.app.domain.backup.ImportPreview
import com.spendtide.app.domain.backup.WarningKind
import com.spendtide.app.domain.category.BuiltinCategoryIds
import com.spendtide.app.domain.category.CategoryRuleError
import com.spendtide.app.domain.category.CategoryRuleException
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.BudgetPreferences
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class ImportServiceTest {
    private lateinit var database: SpendTideDatabase
    private lateinit var budget: FakeBudgetPreferences
    private lateinit var clock: MutableClock
    private lateinit var service: ImportService

    @Before
    fun setUp() {
        database = buildSeededTestDatabase()
        budget = FakeBudgetPreferences()
        clock = MutableClock(Instant.parse("2026-12-24T00:00:00Z"))
        service =
            ImportService(
                database = database,
                categoryDao = database.categoryDao(),
                recordDao = database.recordDao(),
                budgetPreferences = budget,
                clock = clock,
            )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun previewV1UsesDatabaseBuiltinsAndDoesNotWrite() {
        runBlocking {
            val preview = previewV1()

            assertEquals(1, preview.categories.newCategories.size)
            assertEquals(3, preview.records.importable.size)
            assertEquals(BuiltinCategoryIds.forKey("CanYin"), preview.records.importable[0].categoryId)
            assertEquals(VALID_CUSTOM_CATEGORY_ID, preview.records.importable[1].categoryId)
            assertEquals(BuiltinCategoryIds.forKey("XinZi"), preview.records.importable[2].categoryId)
            assertEquals(BudgetAction.USE_BACKUP, preview.budget.defaultAction)
            assertEquals(1_234_567L, preview.budget.backupBudgetMinor)
            assertTrue(preview.canConfirm)
            assertEquals(25, database.categoryDao().getAll().size)
            assertEquals(0, database.recordDao().count())
            assertEquals(0, budget.writeAttempts)
            assertNull(budget.value)
        }
    }

    @Test
    fun confirmV1CommitsCategoriesRecordsAndBudget() {
        runBlocking {
            val preview = previewV1()

            val result = service.confirm(preview, BudgetAction.USE_BACKUP)

            assertEquals(1, result.categoriesInserted)
            assertEquals(3, result.recordsInserted)
            assertEquals(BudgetApplyStatus.APPLIED, result.budget.status)
            assertEquals(1_234_567L, budget.value)
            assertEquals(1, budget.writeAttempts)

            val category = requireNotNull(database.categoryDao().getById(VALID_CUSTOM_CATEGORY_ID))
            assertEquals("咖啡", category.name)
            assertEquals("Coffee", category.legacyUniqueName)
            assertEquals("other", category.iconKey)
            assertEquals("EXPENSE", category.type)
            assertEquals(100, category.sortOrder)
            assertEquals(clock.instant().toEpochMilli(), category.createdAt)
            assertEquals(clock.instant().toEpochMilli(), category.updatedAt)

            assertEquals(3, database.recordDao().count())
            val record = requireNotNull(database.recordDao().getById("33333333-3333-4333-8333-000000000001"))
            assertEquals(BuiltinCategoryIds.forKey("CanYin"), record.categoryId)
            assertEquals("v1-ref-1", record.externalRef)
            assertEquals(Instant.parse("2026-12-20T04:31:00Z").toEpochMilli(), record.createdAt)
        }
    }

    @Test
    fun repeatedPreviewAndConfirmAreIdempotent() {
        runBlocking {
            service.confirm(previewV1(), BudgetAction.USE_BACKUP)

            val secondPreview = previewV1()
            assertTrue(secondPreview.categories.newCategories.isEmpty())
            assertTrue(secondPreview.records.importable.isEmpty())
            assertEquals(3, secondPreview.records.alreadyExistsCount)

            val secondResult = service.confirm(secondPreview, BudgetAction.KEEP_LOCAL)
            assertEquals(0, secondResult.categoriesInserted)
            assertEquals(0, secondResult.recordsInserted)
            assertEquals(BudgetApplyStatus.SKIPPED, secondResult.budget.status)
            assertEquals(26, database.categoryDao().getAll().size)
            assertEquals(3, database.recordDao().count())
            assertEquals(1_234_567L, budget.value)
            assertEquals(1, budget.writeAttempts)
        }
    }

    @Test
    fun confirmMine050ImportsAllRows() {
        runBlocking {
            val preview = previewMine("legacy-050.json")
            assertEquals(0, preview.categories.newCategories.size)
            assertEquals(4, preview.records.importable.size)
            assertEquals(1, preview.warnings.count { it.kind == WarningKind.UNRESOLVED_CATEGORY })

            val result = service.confirm(preview, BudgetAction.NONE)

            assertEquals(0, result.categoriesInserted)
            assertEquals(4, result.recordsInserted)
            assertEquals(BudgetApplyStatus.SKIPPED, result.budget.status)
            assertEquals(0, budget.writeAttempts)
            assertEquals(25, database.categoryDao().getAll().size)
            assertEquals(4, database.recordDao().count())
            val records = database.recordDao().getAll()
            assertTrue(records.all { it.type == CategoryType.EXPENSE.name })
            assertTrue(records.all { it.createdAt == clock.instant().toEpochMilli() })
            val unresolved = records.single { it.note == "未知分类记录" }
            assertEquals(BuiltinCategoryIds.forKey("Other"), unresolved.categoryId)
        }
    }

    @Test
    fun confirmMine062ImportsNewCategoriesAndValidRows() {
        runBlocking {
            val preview = previewMine("legacy-062.json")
            assertEquals(2, preview.categories.newCategories.size)
            assertEquals(4, preview.records.importable.size)
            assertEquals(1, preview.records.fileDuplicateCount)
            assertEquals(2, preview.records.referenceConflictCount)
            assertEquals(4, preview.records.illegalCount)
            assertEquals(1, preview.warnings.count { it.kind == WarningKind.UNKNOWN_ICON })

            val result = service.confirm(preview, BudgetAction.NONE)

            assertEquals(2, result.categoriesInserted)
            assertEquals(4, result.recordsInserted)
            assertEquals(27, database.categoryDao().getAll().size)
            assertEquals(4, database.recordDao().count())
            val categories = database.categoryDao().getAll()
            val custom = categories.single { it.name == "自定义" }
            assertEquals("other", custom.iconKey)
            assertEquals("MyCustom", custom.legacyUniqueName)
            val card = categories.single { it.name == "卡片" }
            assertEquals("card", card.iconKey)
            assertEquals("Card", card.legacyUniqueName)
            assertEquals(
                card.id,
                database
                    .recordDao()
                    .getAll()
                    .single { it.note == "卡片消费" }
                    .categoryId,
            )

            val secondPreview = previewMine("legacy-062.json")
            assertTrue(secondPreview.categories.newCategories.isEmpty())
            assertTrue(secondPreview.records.importable.isEmpty())
            assertEquals(4, secondPreview.records.alreadyExistsCount)
            assertFalse(secondPreview.canConfirm)
            assertEquals(4, database.recordDao().count())
        }
    }

    @Test
    fun confirmDoesNotOverwriteMergedCategory() {
        runBlocking {
            val canYin = requireNotNull(database.categoryDao().getById(BuiltinCategoryIds.forKey("CanYin")))
            database.categoryDao().update(canYin.copy(name = "本地餐饮"))
            val preview = previewV1()
            val merged = preview.categories.mergedCategories.single { it.existing.builtinKey == "CanYin" }
            assertTrue(
                merged.differences.any {
                    it.field == CategoryField.NAME && it.existingValue == "本地餐饮" && it.importedValue == null
                },
            )

            val result = service.confirm(preview, BudgetAction.SKIP)

            assertEquals(1, result.categoriesInserted)
            assertEquals(3, result.recordsInserted)
            assertEquals(BudgetApplyStatus.SKIPPED, result.budget.status)
            assertEquals(0, budget.writeAttempts)
            assertEquals(
                "本地餐饮",
                database.categoryDao().getById(BuiltinCategoryIds.forKey("CanYin"))?.name,
            )
        }
    }

    @Test
    fun roomFailureRollsBackEverythingAndSkipsBudget() {
        runBlocking {
            val preview = previewV1()
            insertConflictingExternalRef()

            assertThrows(SQLiteConstraintException::class.java) {
                runBlocking { service.confirm(preview, BudgetAction.USE_BACKUP) }
            }

            assertEquals(25, database.categoryDao().getAll().size)
            assertNull(database.categoryDao().getById(VALID_CUSTOM_CATEGORY_ID))
            assertEquals(1, database.recordDao().count())
            assertEquals(0, budget.writeAttempts)
            assertNull(budget.value)
        }
    }

    @Test
    fun budgetFailureKeepsRoomCommitAndAllowsRetry() {
        runBlocking {
            budget.failWrites = true
            val preview = previewV1()

            val result = service.confirm(preview, BudgetAction.USE_BACKUP)

            assertEquals(1, result.categoriesInserted)
            assertEquals(3, result.recordsInserted)
            assertEquals(BudgetApplyStatus.FAILED, result.budget.status)
            assertEquals("预算写入失败", result.budget.errorMessage)
            assertNotNull(database.categoryDao().getById(VALID_CUSTOM_CATEGORY_ID))
            assertEquals(3, database.recordDao().count())
            assertEquals(1, budget.writeAttempts)
            assertNull(budget.value)

            budget.failWrites = false
            val retry = service.retryBudget(preview, BudgetAction.USE_BACKUP)

            assertEquals(BudgetApplyStatus.APPLIED, retry.status)
            assertEquals(1_234_567L, budget.value)
            assertEquals(2, budget.writeAttempts)
            assertEquals(3, database.recordDao().count())
        }
    }

    @Test
    fun previewRejectsUnsupportedFilesAndLimits() {
        runBlocking {
            val tooLarge =
                service.previewSpendTide(
                    input = fixtureBytes("v1-valid.json").inputStream(),
                    limits = BackupLimits(maxFileBytes = 10),
                )
            assertEquals(ImportFailureCode.FILE_TOO_LARGE, tooLarge.rejected().code)

            val futureVersion =
                service.previewSpendTide(
                    v1BackupJson(options = V1BackupOptions(formatVersion = "2")).toByteArray().inputStream(),
                )
            assertEquals(ImportFailureCode.UNSUPPORTED_FORMAT_VERSION, futureVersion.rejected().code)

            val nonCny =
                service.previewSpendTide(
                    v1BackupJson(options = V1BackupOptions(currency = "USD")).toByteArray().inputStream(),
                )
            assertEquals(ImportFailureCode.UNSUPPORTED_CURRENCY, nonCny.rejected().code)
        }
    }

    @Test
    fun invalidBudgetActionIsRejectedBeforeWrites() {
        runBlocking {
            val preview = previewV1()

            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { service.confirm(preview, BudgetAction.KEEP_LOCAL) }
            }

            assertEquals(25, database.categoryDao().getAll().size)
            assertEquals(0, database.recordDao().count())
            assertEquals(0, budget.writeAttempts)
        }
    }

    @Test
    fun confirmRejectsNameCollisionCreatedAfterPreview() {
        runBlocking {
            val preview = previewV1()
            val categoryRepository = RoomCategoryRepository(database, database.categoryDao(), clock)
            categoryRepository.createCustom("咖啡", CategoryType.EXPENSE, "food")

            val error =
                assertThrows(CategoryRuleException::class.java) {
                    runBlocking { service.confirm(preview, BudgetAction.USE_BACKUP) }
                }

            assertEquals(CategoryRuleError.NAME_CONFLICT, error.rule)
            assertEquals(26, database.categoryDao().getAll().size)
            assertNull(database.categoryDao().getById(VALID_CUSTOM_CATEGORY_ID))
            assertEquals(0, database.recordDao().count())
            assertEquals(0, budget.writeAttempts)
            assertNull(budget.value)
        }
    }

    private suspend fun previewV1(): ImportPreview {
        val input = fixtureBytes("v1-valid.json").inputStream()
        return service.previewSpendTide(input).ready()
    }

    private suspend fun previewMine(name: String): ImportPreview {
        val input = fixtureBytes(name).inputStream()
        return service.previewMine(input).ready()
    }

    private suspend fun insertConflictingExternalRef() {
        database.recordDao().insert(
            RecordEntity(
                id = "99999999-9999-4999-8999-000000000001",
                categoryId = BuiltinCategoryIds.forKey("CanYin"),
                type = "EXPENSE",
                amountMinor = 1L,
                note = "",
                occurredAt = 1_700_000_000_000L,
                createdAt = 1_700_000_000_000L,
                updatedAt = 1_700_000_000_000L,
                externalRef = "v1-ref-1",
            ),
        )
    }

    private class FakeBudgetPreferences : BudgetPreferences {
        var value: Long? = null
        var failWrites: Boolean = false
        var writeAttempts: Int = 0

        override suspend fun getMonthlyBudget(): Long? = value

        override suspend fun setMonthlyBudget(value: Long?) {
            writeAttempts += 1
            if (failWrites) throw IOException("simulated budget failure")
            this.value = value
        }
    }

    private class MutableClock(
        var current: Instant,
    ) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this

        override fun instant(): Instant = current
    }
}
