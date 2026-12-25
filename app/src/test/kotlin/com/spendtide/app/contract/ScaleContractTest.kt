package com.spendtide.app.contract

import com.spendtide.app.domain.backup.IndexedRecord
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.backup.RecordPlanning
import com.spendtide.app.domain.category.CategoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

private const val LARGE_LEDGER_SIZE = 50_000

class ScaleContractTest {
    @Test(timeout = 30_000)
    fun largeExistingLedgerLookupsUseIndexes() {
        val occurredAt = Instant.parse("2026-01-01T00:00:00Z")
        val existing =
            List(LARGE_LEDGER_SIZE) { index ->
                LedgerRecord(
                    id = "existing-$index",
                    categoryId = "category",
                    type = CategoryType.EXPENSE,
                    amountMinor = index.toLong() + 1,
                    note = "note",
                    occurredAt = occurredAt,
                )
            }
        val candidates = existing.mapIndexed { index, record -> IndexedRecord(index, record) }

        val preview = RecordPlanning.plan(candidates, existing, emptyList(), LARGE_LEDGER_SIZE)

        assertEquals(LARGE_LEDGER_SIZE, preview.alreadyExistsCount)
        assertTrue(preview.importable.isEmpty())
    }
}
