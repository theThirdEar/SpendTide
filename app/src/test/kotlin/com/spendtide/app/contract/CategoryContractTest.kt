package com.spendtide.app.contract

import com.spendtide.app.domain.backup.CategoryField
import com.spendtide.app.domain.backup.ImportPreviewEngine
import com.spendtide.app.domain.backup.WarningKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryContractTest {
    @Test
    fun v1CustomCategoryMatchesExistingCustomByName() {
        val category =
            v1CategoryJson(
                CUSTOM_CATEGORY_ID,
                V1CategoryOptions(name = "  coffee  "),
            )
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(categoriesJson = "[$category]").toByteArray(),
                    ledgerWithCustomCategory(),
                ).ready()

        assertEquals(1, preview.categories.sourceCount)
        assertTrue(preview.categories.newCategories.isEmpty())
        assertEquals(1, preview.categories.mergedCategories.size)
        assertEquals(
            EXISTING_CUSTOM_CATEGORY_ID,
            preview.categories.mergedCategories
                .single()
                .existing.id,
        )
        assertTrue(preview.categories.conflicts.isEmpty())
    }

    @Test
    fun v1CategoryTypeMismatchConflicts() {
        val category =
            v1CategoryJson(
                CUSTOM_CATEGORY_ID,
                V1CategoryOptions(
                    builtinKey = "CanYin",
                    iconKey = "food",
                    type = "INCOME",
                    sortOrder = 1,
                    legacyUniqueName = "CanYin",
                ),
            )
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(categoriesJson = "[$category]").toByteArray(),
                    builtinsLedger(),
                ).ready()

        assertTrue(preview.categories.newCategories.isEmpty())
        assertTrue(preview.categories.mergedCategories.isEmpty())
        assertEquals(
            setOf(0),
            preview.categories.conflicts
                .map { it.sourceIndex }
                .toSet(),
        )
    }

    @Test
    fun v1UnknownBuiltinKeyIsAnIllegalRow() {
        val category =
            v1CategoryJson(
                CUSTOM_CATEGORY_ID,
                V1CategoryOptions(builtinKey = "NoSuchBuiltin"),
            )
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(categoriesJson = "[$category]").toByteArray(),
                    builtinsLedger(),
                ).ready()

        assertEquals(1, preview.categories.illegalRows.size)
        assertTrue(preview.categories.newCategories.isEmpty())
        assertTrue(preview.categories.mergedCategories.isEmpty())
    }

    @Test
    fun v1CustomNameCollidingWithBuiltinAliasConflicts() {
        val category = v1CategoryJson(CUSTOM_CATEGORY_ID, V1CategoryOptions(name = "Dining"))
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(categoriesJson = "[$category]").toByteArray(),
                    builtinsLedger(),
                ).ready()

        assertTrue(preview.categories.newCategories.isEmpty())
        assertTrue(preview.categories.mergedCategories.isEmpty())
        assertEquals(
            setOf(0),
            preview.categories.conflicts
                .map { it.sourceIndex }
                .toSet(),
        )
    }

    @Test
    fun v1DuplicateCategoryIdWithSameContentIsDeduplicated() {
        val category =
            v1CategoryJson(
                CUSTOM_CATEGORY_ID,
                V1CategoryOptions(name = "测试分类", legacyUniqueName = "DupCategory"),
            )
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(categoriesJson = "[$category,$category]").toByteArray(),
                    builtinsLedger(),
                ).ready()

        assertEquals(2, preview.categories.sourceCount)
        assertEquals(1, preview.categories.newCategories.size)
        assertTrue(preview.categories.conflicts.isEmpty())
        assertEquals(
            1,
            preview.warnings.count { it.kind == WarningKind.DUPLICATE_CATEGORY_ROW },
        )
    }

    @Test
    fun v1DuplicateCategoryIdWithDifferentContentConflicts() {
        val first = v1CategoryJson(CUSTOM_CATEGORY_ID, V1CategoryOptions(name = "测试分类一"))
        val second =
            v1CategoryJson(
                CUSTOM_CATEGORY_ID,
                V1CategoryOptions(name = "测试分类二", sortOrder = 101),
            )
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(categoriesJson = "[$first,$second]").toByteArray(),
                    builtinsLedger(),
                ).ready()

        assertTrue(preview.categories.newCategories.isEmpty())
        assertEquals(
            setOf(0, 1),
            preview.categories.conflicts
                .map { it.sourceIndex }
                .toSet(),
        )
        assertTrue(preview.records.importable.isEmpty())
    }

    @Test
    fun v1MergedCategoryListsFieldDifferences() {
        val category =
            v1CategoryJson(
                builtinId("CanYin"),
                V1CategoryOptions(
                    builtinKey = "CanYin",
                    name = "Food",
                    iconKey = "other",
                    sortOrder = 99,
                ),
            )
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(categoriesJson = "[$category]").toByteArray(),
                    builtinsLedger(),
                ).ready()

        val merged = preview.categories.mergedCategories.single()
        assertEquals(
            setOf(CategoryField.NAME, CategoryField.ICON_KEY, CategoryField.SORT_ORDER),
            merged.differences.map { it.field }.toSet(),
        )
    }
}
