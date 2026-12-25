package com.spendtide.app.contract

import com.spendtide.app.domain.backup.BackupLimits
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.ImportFailureCode
import com.spendtide.app.domain.backup.ImportPreviewEngine
import com.spendtide.app.domain.backup.WarningKind
import com.spendtide.app.domain.category.CategoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MineContractTest {
    @Test
    fun missingMetadataDefaultsToClientCodeZeroAndMissingCategoryListIsEmpty() {
        val record =
            mineRecordJson(
                MineRecordOptions(
                    amount = "1.0",
                    note = "fallback",
                    categoryName = "Other",
                    syncId = "sync-0",
                    type = "1",
                ),
            )
        val json =
            mineBackupJson(
                metadataJson = null,
                categoriesJson = null,
                expensesJson = "[$record]",
            )
        val preview = ImportPreviewEngine.previewMine(json.toByteArray(), builtinsLedger()).ready()

        assertEquals(0, preview.categories.sourceCount)
        assertTrue(preview.categories.newCategories.isEmpty())
        assertTrue(preview.categories.mergedCategories.isEmpty())
        assertEquals(1, preview.records.sourceCount)
        assertEquals(1, preview.records.importable.size)
        val imported = preview.records.importable.single()
        assertEquals(CategoryType.EXPENSE, imported.type)
        assertEquals(builtinId("Other"), imported.categoryId)
        assertEquals(100L, imported.amountMinor)
        assertEquals("mine:sync:sync-0", imported.externalRef)

        val mine = requireNotNull(preview.mine)
        assertEquals(0, mine.clientVersionCode)
        assertEquals("", mine.clientVersion)
        assertEquals("", mine.deviceName)
        assertEquals(0L, mine.backupDate)
        assertEquals(0, mine.declaredRecordCount)
        assertEquals(setOf(0L), mine.accountIds)
        assertNull(preview.budget.backupBudgetMinor)
        assertEquals(BudgetAction.NONE, preview.budget.defaultAction)
    }

    @Test
    fun oldSemanticsIgnoresTypeNineAndCategoryUniqueName() {
        val category =
            mineCategoryJson(
                type = "1",
                name = "餐饮",
                icon = "CanYin",
                uniqueName = null,
            )
        val record =
            mineRecordJson(
                MineRecordOptions(
                    type = "1",
                    syncId = "old-1",
                    categoryUniqueName = "XinZi",
                ),
            )
        val json =
            mineBackupJson(
                metadataJson = """{"client_version_code":59}""",
                categoriesJson = "[$category]",
                expensesJson = "[$record]",
            )
        val preview = ImportPreviewEngine.previewMine(json.toByteArray(), builtinsLedger()).ready()

        assertEquals(1, preview.categories.mergedCategories.size)
        assertEquals(
            "CanYin",
            preview.categories.mergedCategories
                .single()
                .existing.builtinKey,
        )
        assertTrue(preview.categories.newCategories.isEmpty())
        val imported = preview.records.importable.single()
        assertEquals(CategoryType.EXPENSE, imported.type)
        assertEquals(builtinId("CanYin"), imported.categoryId)
        assertEquals("mine:sync:old-1", imported.externalRef)
    }

    @Test
    fun modernRecordPrefersCategoryUniqueNameOverName() {
        val categories =
            listOf(
                mineCategoryJson(type = "0", name = "餐饮", icon = "CanYin", uniqueName = "CanYin"),
                mineCategoryJson(type = "1", name = "工资", icon = "XinZi", uniqueName = "XinZi"),
            ).joinToString(",", "[", "]")
        val record =
            mineRecordJson(
                MineRecordOptions(
                    type = "1",
                    syncId = "prefer-key",
                    categoryUniqueName = "XinZi",
                ),
            )
        val json =
            mineBackupJson(
                metadataJson = """{"client_version_code":62}""",
                categoriesJson = categories,
                expensesJson = "[$record]",
            )
        val preview = ImportPreviewEngine.previewMine(json.toByteArray(), builtinsLedger()).ready()

        val imported = preview.records.importable.single()
        assertEquals(CategoryType.INCOME, imported.type)
        assertEquals(builtinId("XinZi"), imported.categoryId)
    }

    @Test
    fun identicalRecordsWithoutSyncIdAtDifferentIndicesAreNotDeduplicated() {
        val category = mineCategoryJson(name = "餐饮", icon = "CanYin", uniqueName = "CanYin")
        val record =
            mineRecordJson(
                MineRecordOptions(note = "same", categoryUniqueName = "CanYin"),
            )
        val json =
            mineBackupJson(
                metadataJson = """{"client_version_code":62}""",
                categoriesJson = "[$category]",
                expensesJson = "[$record,$record]",
            )
        val bytes = json.toByteArray()
        val sha = sha256Hex(bytes)
        val preview = ImportPreviewEngine.previewMine(bytes, builtinsLedger()).ready()

        assertEquals(2, preview.records.importable.size)
        assertEquals(0, preview.records.fileDuplicateCount)
        assertEquals(
            listOf("mine:file:$sha:0", "mine:file:$sha:1"),
            preview.records.importable.map { it.externalRef },
        )
    }

    @Test
    fun categoryWithoutUniqueNameOrIconGetsGeneratedKey() {
        val category = mineCategoryJson(type = "0", name = "测试", icon = "", uniqueName = "")
        val json =
            mineBackupJson(
                metadataJson = """{"client_version_code":62}""",
                categoriesJson = "[$category]",
            )
        val bytes = json.toByteArray()
        val sha = sha256Hex(bytes)
        val preview = ImportPreviewEngine.previewMine(bytes, builtinsLedger()).ready()

        val created = preview.categories.newCategories.single()
        assertEquals("minecat:${sha.take(40)}:0", created.legacyUniqueName)
        assertEquals("测试", created.name)
    }

    @Test
    fun mineAmountUsesHalfUpToCents() {
        val category = mineCategoryJson()
        val record =
            mineRecordJson(
                MineRecordOptions(
                    amount = "1.005",
                    syncId = "round-1",
                    categoryUniqueName = "CanYin",
                ),
            )
        val json =
            mineBackupJson(
                metadataJson = """{"client_version_code":62}""",
                categoriesJson = "[$category]",
                expensesJson = "[$record]",
            )
        val preview = ImportPreviewEngine.previewMine(json.toByteArray(), builtinsLedger()).ready()

        assertEquals(
            101L,
            preview.records.importable
                .single()
                .amountMinor,
        )
    }

    @Test
    fun mineCategoryMatchesBuiltinAliasByName() {
        val category =
            mineCategoryJson(
                type = "0",
                name = "Dining",
                icon = "NoSuchIcon",
                uniqueName = "",
            )
        val json =
            mineBackupJson(
                metadataJson = """{"client_version_code":62}""",
                categoriesJson = "[$category]",
            )
        val preview = ImportPreviewEngine.previewMine(json.toByteArray(), builtinsLedger()).ready()

        assertEquals(1, preview.categories.sourceCount)
        assertTrue(preview.categories.newCategories.isEmpty())
        assertEquals(1, preview.categories.mergedCategories.size)
        assertEquals(
            "CanYin",
            preview.categories.mergedCategories
                .single()
                .existing.builtinKey,
        )
        assertEquals(
            1,
            preview.warnings.count { it.kind == WarningKind.UNKNOWN_ICON },
        )
    }

    @Test
    fun mineRecordCountLimitAndFileSizeLimitAreEnforced() {
        val tooManyRecords = List(200_001) { "null" }.joinToString(",", "[", "]")
        val countJson =
            mineBackupJson(
                metadataJson = """{"client_version_code":62}""",
                expensesJson = tooManyRecords,
            )
        assertEquals(
            ImportFailureCode.EXCEEDS_LIMIT,
            ImportPreviewEngine.previewMine(countJson.toByteArray(), builtinsLedger()).rejected().code,
        )

        val smallJson =
            mineBackupJson(
                metadataJson = """{"client_version_code":62}""",
            )
        assertEquals(
            ImportFailureCode.FILE_TOO_LARGE,
            ImportPreviewEngine
                .previewMine(
                    smallJson.toByteArray(),
                    builtinsLedger(),
                    limits = BackupLimits(maxFileBytes = 16),
                ).rejected()
                .code,
        )
    }

    @Test
    fun expenseListMustBeAnArray() {
        val json =
            mineBackupJson(
                metadataJson = """{"client_version_code":62}""",
                expensesJson = "\"not-an-array\"",
            )
        assertEquals(
            ImportFailureCode.INVALID_STRUCTURE,
            ImportPreviewEngine.previewMine(json.toByteArray(), builtinsLedger()).rejected().code,
        )
    }

    @Test
    fun noteTruncatesByUnicodeCodePoints() {
        val longNote = "😀".repeat(201)
        val category = mineCategoryJson(name = "餐饮", icon = "CanYin", uniqueName = "CanYin")
        val record =
            mineRecordJson(
                MineRecordOptions(
                    note = longNote,
                    syncId = "note-1",
                    categoryUniqueName = "CanYin",
                ),
            )
        val json =
            mineBackupJson(
                metadataJson = """{"client_version_code":62}""",
                categoriesJson = "[$category]",
                expensesJson = "[$record]",
            )
        val preview = ImportPreviewEngine.previewMine(json.toByteArray(), builtinsLedger()).ready()

        val imported = preview.records.importable.single()
        assertEquals("😀".repeat(200), imported.note)
        assertEquals(200, imported.note.codePointCount(0, imported.note.length))
        assertEquals(
            1,
            preview.warnings.count { it.kind == WarningKind.NOTE_TRUNCATED },
        )
    }

    @Test
    fun whitespaceOnlyAndEmptySyncIdsUseFileReference() {
        val category = mineCategoryJson(name = "餐饮", icon = "CanYin", uniqueName = "CanYin")
        val records =
            listOf(
                mineRecordJson(
                    MineRecordOptions(
                        amount = "1.0",
                        note = "blank",
                        syncId = "   ",
                        categoryUniqueName = "CanYin",
                    ),
                ),
                mineRecordJson(
                    MineRecordOptions(
                        amount = "2.0",
                        note = "empty",
                        syncId = "",
                        categoryUniqueName = "CanYin",
                    ),
                ),
            ).joinToString(",", "[", "]")
        val json =
            mineBackupJson(
                metadataJson = """{"client_version_code":62}""",
                categoriesJson = "[$category]",
                expensesJson = records,
            )
        val bytes = json.toByteArray()
        val sha = sha256Hex(bytes)
        val preview = ImportPreviewEngine.previewMine(bytes, builtinsLedger()).ready()

        assertEquals(2, preview.records.importable.size)
        assertEquals(
            listOf("mine:file:$sha:0", "mine:file:$sha:1"),
            preview.records.importable.map { it.externalRef },
        )
    }

    @Test
    fun mineDoesNotTouchBudget() {
        val existing = builtinsLedger().copy(monthlyBudgetMinor = 888L)
        val preview =
            ImportPreviewEngine
                .previewMine(
                    fixtureBytes("legacy-050.json"),
                    existing,
                ).ready()

        assertNull(preview.budget.backupBudgetMinor)
        assertEquals(BudgetAction.NONE, preview.budget.defaultAction)
        assertEquals(888L, preview.budget.effectiveBudgetMinor)
    }

    @Test
    fun mineCategoryCountRespectsSharedLimit() {
        val categories =
            (0 until 3).joinToString(",", "[", "]") { index ->
                mineCategoryJson(
                    name = "Category $index",
                    icon = "Other",
                    uniqueName = "unique-$index",
                )
            }
        val bytes = mineBackupJson(categoriesJson = categories).toByteArray()

        val failure =
            ImportPreviewEngine
                .previewMine(
                    bytes,
                    builtinsLedger(),
                    BackupLimits(maxCategories = 2),
                ).rejected()

        assertEquals(ImportFailureCode.EXCEEDS_LIMIT, failure.code)
    }
}
