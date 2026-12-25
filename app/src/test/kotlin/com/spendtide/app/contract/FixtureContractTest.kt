package com.spendtide.app.contract

import com.spendtide.app.domain.backup.BackupFormat
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.ImportPreviewEngine
import com.spendtide.app.domain.backup.WarningKind
import com.spendtide.app.domain.category.CategoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FixtureContractTest {
    @Test
    fun legacy050FixtureUsesDefaultsAndFileReferences() {
        val bytes = fixtureBytes("legacy-050.json")
        val sha = sha256Hex(bytes)
        val preview = ImportPreviewEngine.previewMine(bytes, builtinsLedger()).ready()

        assertEquals(BackupFormat.MINE_LEGACY, preview.format)
        assertEquals(sha, preview.fileSha256)
        assertEquals(3, preview.categories.sourceCount)
        assertEquals(0, preview.categories.newCategories.size)
        assertEquals(3, preview.categories.mergedCategories.size)
        assertEquals(
            setOf("CanYin", "JiaoTong", "Other"),
            preview.categories.mergedCategories
                .map { it.existing.builtinKey }
                .toSet(),
        )
        assertTrue(preview.categories.conflicts.isEmpty())
        assertTrue(preview.categories.illegalRows.isEmpty())

        assertEquals(4, preview.records.sourceCount)
        assertEquals(4, preview.records.importable.size)
        assertEquals(0, preview.records.fileDuplicateCount)
        assertEquals(0, preview.records.alreadyExistsCount)
        assertEquals(0, preview.records.referenceConflictCount)
        assertEquals(0, preview.records.illegalCount)
        assertEquals(
            (0 until 4).map { "mine:file:$sha:$it" },
            preview.records.importable.map { it.externalRef },
        )
        assertEquals(listOf(1234L, 800L, 650L, 5L), preview.records.importable.map { it.amountMinor })
        assertTrue(preview.records.importable.all { it.type == CategoryType.EXPENSE })
        assertEquals(builtinId("Other"), preview.records.importable[3].categoryId)
        assertEquals(
            1,
            preview.warnings.count { it.kind == WarningKind.UNRESOLVED_CATEGORY },
        )

        val mine = requireNotNull(preview.mine)
        assertEquals(50, mine.clientVersionCode)
        assertEquals("0.5.0", mine.clientVersion)
        assertEquals("synthetic-050", mine.deviceName)
        assertEquals(1_700_000_000_000L, mine.backupDate)
        assertEquals(4, mine.declaredRecordCount)
        assertEquals(setOf(0L), mine.accountIds)
        assertNull(preview.budget.backupBudgetMinor)
        assertEquals(BudgetAction.NONE, preview.budget.defaultAction)
        assertTrue(preview.canConfirm)
    }

    @Test
    fun legacy062FixtureMapsNumericKeysAndSeparatesCounts() {
        val bytes = fixtureBytes("legacy-062.json")
        val sha = sha256Hex(bytes)
        val preview = ImportPreviewEngine.previewMine(bytes, builtinsLedger()).ready()

        assertEquals(BackupFormat.MINE_LEGACY, preview.format)
        assertEquals(4, preview.categories.sourceCount)
        assertEquals(2, preview.categories.newCategories.size)
        assertEquals(2, preview.categories.mergedCategories.size)
        assertEquals(
            setOf("CanYin", "XinZi"),
            preview.categories.mergedCategories
                .map { it.existing.builtinKey }
                .toSet(),
        )
        assertEquals(
            setOf("自定义", "卡片"),
            preview.categories.newCategories
                .map { it.name }
                .toSet(),
        )
        val custom = preview.categories.newCategories.single { it.name == "自定义" }
        assertEquals("other", custom.iconKey)
        assertEquals("MyCustom", custom.legacyUniqueName)
        val card = preview.categories.newCategories.single { it.name == "卡片" }
        assertEquals("card", card.iconKey)
        assertEquals("Card", card.legacyUniqueName)
        assertTrue(preview.categories.conflicts.isEmpty())
        assertTrue(preview.categories.illegalRows.isEmpty())

        assertEquals(11, preview.records.sourceCount)
        assertEquals(4, preview.records.importable.size)
        assertEquals(1, preview.records.fileDuplicateCount)
        assertEquals(0, preview.records.alreadyExistsCount)
        assertEquals(2, preview.records.referenceConflictCount)
        assertEquals(4, preview.records.illegalCount)
        assertEquals(
            listOf(
                "mine:sync:dup-1",
                "mine:sync:salary-1",
                "mine:file:$sha:3",
                "mine:sync:unknown-cat",
            ),
            preview.records.importable.map { it.externalRef },
        )
        assertEquals(
            listOf(1250L, 500000L, 800L, 320L),
            preview.records.importable.map { it.amountMinor },
        )
        assertEquals(
            listOf(CategoryType.EXPENSE, CategoryType.INCOME, CategoryType.EXPENSE, CategoryType.EXPENSE),
            preview.records.importable.map { it.type },
        )
        assertEquals(card.id, preview.records.importable[2].categoryId)
        assertEquals(builtinId("Other"), preview.records.importable[3].categoryId)
        assertEquals(2, preview.records.conflictIssues.size)
        assertEquals(4, preview.records.illegalIssues.size)
    }

    @Test
    fun legacy062FixtureReportsWarningsAndMetadata() {
        val preview =
            ImportPreviewEngine
                .previewMine(
                    fixtureBytes("legacy-062.json"),
                    builtinsLedger(),
                ).ready()
        val warningCounts = preview.warnings.groupingBy { it.kind }.eachCount()
        assertEquals(1, warningCounts[WarningKind.UNKNOWN_ICON] ?: 0)
        assertEquals(1, warningCounts[WarningKind.MULTIPLE_ACCOUNT_IDS] ?: 0)
        assertEquals(1, warningCounts[WarningKind.UNRESOLVED_CATEGORY] ?: 0)
        assertEquals(0, warningCounts[WarningKind.NOTE_TRUNCATED] ?: 0)

        val mine = requireNotNull(preview.mine)
        assertEquals(62, mine.clientVersionCode)
        assertEquals(11, mine.declaredRecordCount)
        assertEquals(setOf(0L, 1L, 2L), mine.accountIds)
        assertNull(preview.budget.backupBudgetMinor)
        assertEquals(BudgetAction.NONE, preview.budget.defaultAction)
    }

    @Test
    fun v1ValidFixturePlansCategoriesRecordsAndBudget() {
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    fixtureBytes("v1-valid.json"),
                    builtinsLedger(),
                ).ready()

        assertEquals(BackupFormat.SPENDTIDE_V1, preview.format)
        assertNull(preview.mine)
        assertEquals(3, preview.categories.sourceCount)
        assertEquals(1, preview.categories.newCategories.size)
        assertEquals(2, preview.categories.mergedCategories.size)
        assertEquals(
            setOf("CanYin", "XinZi"),
            preview.categories.mergedCategories
                .map { it.existing.builtinKey }
                .toSet(),
        )
        assertTrue(preview.categories.conflicts.isEmpty())
        assertTrue(preview.categories.illegalRows.isEmpty())

        val newCategory = preview.categories.newCategories.single()
        assertEquals(VALID_CUSTOM_CATEGORY_ID, newCategory.id)
        assertEquals("咖啡", newCategory.name)
        assertEquals("Coffee", newCategory.legacyUniqueName)
        assertEquals("other", newCategory.iconKey)
        assertEquals(CategoryType.EXPENSE, newCategory.type)
        assertEquals(100, newCategory.sortOrder)
        assertFalse(newCategory.isSystem)

        assertEquals(3, preview.records.sourceCount)
        assertEquals(3, preview.records.importable.size)
        assertEquals(0, preview.records.fileDuplicateCount)
        assertEquals(0, preview.records.alreadyExistsCount)
        assertEquals(0, preview.records.referenceConflictCount)
        assertEquals(0, preview.records.illegalCount)
        assertEquals(builtinId("CanYin"), preview.records.importable[0].categoryId)
        assertEquals(VALID_CUSTOM_CATEGORY_ID, preview.records.importable[1].categoryId)
        assertEquals(builtinId("XinZi"), preview.records.importable[2].categoryId)
        assertEquals("", preview.records.importable[1].note)
        assertEquals("v1-ref-1", preview.records.importable[0].externalRef)
        assertNull(preview.records.importable[1].externalRef)
        assertTrue(preview.warnings.isEmpty())

        assertEquals(null, preview.budget.localBudgetMinor)
        assertEquals(1_234_567L, preview.budget.backupBudgetMinor)
        assertEquals(BudgetAction.USE_BACKUP, preview.budget.defaultAction)
        assertEquals(
            listOf(BudgetAction.USE_BACKUP, BudgetAction.SKIP),
            preview.budget.availableActions,
        )
        assertEquals(1_234_567L, preview.budget.effectiveBudgetMinor)
        assertTrue(preview.canConfirm)
    }

    @Test
    fun v1InvalidConflictFixtureSeparatesIllegalAndConflicts() {
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    fixtureBytes("v1-invalid-conflict.json"),
                    builtinsLedger(),
                ).ready()

        assertEquals(1, preview.categories.sourceCount)
        assertEquals(1, preview.categories.newCategories.size)
        val category = preview.categories.newCategories.single()
        assertEquals(CUSTOM_CATEGORY_ID, category.id)
        assertEquals("测试分类", category.name)
        assertEquals("other", category.iconKey)
        assertTrue(preview.categories.mergedCategories.isEmpty())
        assertEquals(
            1,
            preview.warnings.count { it.kind == WarningKind.UNKNOWN_ICON },
        )

        assertEquals(5, preview.records.sourceCount)
        assertEquals(1, preview.records.importable.size)
        assertEquals(1, preview.records.fileDuplicateCount)
        assertEquals(0, preview.records.alreadyExistsCount)
        assertEquals(2, preview.records.referenceConflictCount)
        assertEquals(1, preview.records.illegalCount)
        assertEquals(2, preview.records.conflictIssues.size)
        assertEquals(1, preview.records.illegalIssues.size)
        assertEquals(
            "55555555-5555-4555-8555-000000000001",
            preview.records.importable
                .single()
                .id,
        )
        assertEquals(
            CUSTOM_CATEGORY_ID,
            preview.records.importable
                .single()
                .categoryId,
        )

        assertNull(preview.budget.backupBudgetMinor)
        assertEquals(BudgetAction.NONE, preview.budget.defaultAction)
        assertTrue(preview.canConfirm)
    }
}
