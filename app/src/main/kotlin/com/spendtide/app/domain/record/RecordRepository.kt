package com.spendtide.app.domain.record

import com.spendtide.app.domain.backup.LedgerRecord
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface RecordRepository {
    fun observeAll(): Flow<List<LedgerRecord>>

    suspend fun getAll(): List<LedgerRecord>

    suspend fun getById(id: String): LedgerRecord?

    fun observeBetween(
        startInclusive: Instant,
        endExclusive: Instant,
    ): Flow<List<LedgerRecord>>

    fun observeById(id: String): Flow<LedgerRecord?>

    fun search(
        noteQuery: String,
        categoryIds: Set<String>,
    ): Flow<List<LedgerRecord>>

    suspend fun create(
        categoryId: String,
        amountMinor: Long,
        note: String,
        occurredAt: Instant,
    ): LedgerRecord

    suspend fun update(
        id: String,
        categoryId: String,
        amountMinor: Long,
        note: String,
        occurredAt: Instant,
    ): LedgerRecord

    suspend fun delete(id: String)

    suspend fun restore(record: LedgerRecord)
}
