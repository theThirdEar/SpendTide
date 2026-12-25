package com.spendtide.app.contract

import com.spendtide.app.domain.backup.ImportPreviewEngine
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class IdempotencyContractTest {
    @Test
    fun v1ReimportIsIdempotent() {
        val bytes = fixtureBytes("v1-valid.json")
        val first = ImportPreviewEngine.previewSpendTide(bytes, builtinsLedger()).ready()
        val existing = builtinsLedger().withImported(first)
        val second = ImportPreviewEngine.previewSpendTide(bytes, existing).ready()

        assertTrue(second.categories.newCategories.isEmpty())
        assertTrue(second.records.importable.isEmpty())
        assertEquals(3, second.records.alreadyExistsCount)
        assertEquals(0, second.records.fileDuplicateCount)
        assertEquals(0, second.records.referenceConflictCount)
        assertEquals(0, second.records.illegalCount)
        assertTrue(second.records.conflictIssues.isEmpty())
        assertTrue(second.records.illegalIssues.isEmpty())
    }

    @Test
    fun mineReimportIsIdempotent() {
        val bytes = fixtureBytes("legacy-062.json")
        val first = ImportPreviewEngine.previewMine(bytes, builtinsLedger()).ready()
        val existing = builtinsLedger().withImported(first)
        val second = ImportPreviewEngine.previewMine(bytes, existing).ready()

        assertTrue(second.categories.newCategories.isEmpty())
        assertTrue(second.records.importable.isEmpty())
        assertEquals(1, second.records.fileDuplicateCount)
        assertEquals(4, second.records.alreadyExistsCount)
        assertEquals(2, second.records.referenceConflictCount)
        assertEquals(4, second.records.illegalCount)
        assertFalse(second.canConfirm)
    }

    @Test
    fun v1ExistingRecordWithSameIdButDifferentContentIsAConflict() {
        val existingRecord =
            LedgerRecord(
                id = "33333333-3333-4333-8333-000000000001",
                categoryId = builtinId("CanYin"),
                type = CategoryType.EXPENSE,
                amountMinor = 1L,
                note = "existing",
                occurredAt = Instant.parse("2026-12-19T00:00:00Z"),
            )
        val existing = builtinsLedger().copy(records = listOf(existingRecord))
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    fixtureBytes("v1-valid.json"),
                    existing,
                ).ready()

        assertEquals(2, preview.records.importable.size)
        assertEquals(1, preview.records.referenceConflictCount)
        assertEquals(0, preview.records.alreadyExistsCount)
        assertEquals(1, preview.records.conflictIssues.size)
        assertEquals(1, preview.categories.newCategories.size)
    }

    @Test
    fun mineExistingRecordWithSameSyncIdButDifferentContentIsAConflict() {
        val bytes = fixtureBytes("legacy-062.json")
        val first = ImportPreviewEngine.previewMine(bytes, builtinsLedger()).ready()
        val imported = builtinsLedger().withImported(first)
        val mutated =
            imported.copy(
                records =
                    imported.records.map { record ->
                        if (record.externalRef == "mine:sync:salary-1") {
                            record.copy(amountMinor = 999_999L)
                        } else {
                            record
                        }
                    },
            )
        val preview = ImportPreviewEngine.previewMine(bytes, mutated).ready()

        assertTrue(preview.records.importable.isEmpty())
        assertEquals(1, preview.records.fileDuplicateCount)
        assertEquals(3, preview.records.alreadyExistsCount)
        assertEquals(3, preview.records.referenceConflictCount)
        assertEquals(4, preview.records.illegalCount)
        assertEquals(3, preview.records.conflictIssues.size)
        assertEquals(
            999_999L,
            mutated.records.single { it.externalRef == "mine:sync:salary-1" }.amountMinor,
        )
    }
}
