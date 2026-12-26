package com.spendtide.app.data.repository

import androidx.room.withTransaction
import com.spendtide.app.data.local.CategoryDao
import com.spendtide.app.data.local.RecordDao
import com.spendtide.app.data.local.RecordQueryDao
import com.spendtide.app.data.local.SpendTideDatabase
import com.spendtide.app.data.local.toDomain
import com.spendtide.app.data.local.toEntity
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.record.RecordRepository
import com.spendtide.app.domain.record.RecordRuleError
import com.spendtide.app.domain.record.RecordRuleException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private const val NO_CATEGORY_ID = ""

@Singleton
class RoomRecordRepository
    @Inject
    constructor(
        private val database: SpendTideDatabase,
        private val categoryDao: CategoryDao,
        private val recordDao: RecordDao,
        private val recordQueryDao: RecordQueryDao,
        private val clock: Clock,
    ) : RecordRepository {
        override fun observeAll(): Flow<List<LedgerRecord>> =
            recordDao.observeAll().map { records ->
                records.map { it.toDomain() }
            }

        override suspend fun getAll(): List<LedgerRecord> = recordDao.getAll().map { it.toDomain() }

        override suspend fun getById(id: String): LedgerRecord? = recordDao.getById(id)?.toDomain()

        override fun observeBetween(
            startInclusive: Instant,
            endExclusive: Instant,
        ): Flow<List<LedgerRecord>> =
            recordQueryDao
                .observeBetween(startInclusive.toEpochMilli(), endExclusive.toEpochMilli())
                .map { records -> records.map { it.toDomain() } }

        override fun observeById(id: String): Flow<LedgerRecord?> {
            val record = recordQueryDao.observeById(id)
            return record.map { it?.toDomain() }
        }

        override fun search(
            noteQuery: String,
            categoryIds: Set<String>,
        ): Flow<List<LedgerRecord>> {
            val normalizedQuery = noteQuery.trim().lowercase(Locale.ROOT)
            if (normalizedQuery.isEmpty()) return flowOf(emptyList())
            val pattern = "%${escapeLikePattern(normalizedQuery)}%"
            val ids = categoryIds.ifEmpty { setOf(NO_CATEGORY_ID) }.toList()
            return recordQueryDao
                .observeSearch(pattern, ids)
                .map { records -> records.map { it.toDomain() } }
        }

        override suspend fun create(
            categoryId: String,
            amountMinor: Long,
            note: String,
            occurredAt: Instant,
        ): LedgerRecord =
            database.withTransaction {
                val category = requireCategory(categoryDao, categoryId)
                RecordValidator.validate(amountMinor, note, occurredAt)
                val now = clock.instant()
                val record =
                    LedgerRecord(
                        id = UUID.randomUUID().toString(),
                        categoryId = categoryId,
                        type = CategoryType.valueOf(category.type),
                        amountMinor = amountMinor,
                        note = note,
                        occurredAt = occurredAt,
                        createdAt = now,
                        updatedAt = now,
                        externalRef = null,
                    )
                recordDao.insert(record.toEntity())
                record
            }

        override suspend fun update(
            id: String,
            categoryId: String,
            amountMinor: Long,
            note: String,
            occurredAt: Instant,
        ): LedgerRecord =
            database.withTransaction {
                val current = requireRecord(recordDao, id).toDomain()
                val category = requireCategory(categoryDao, categoryId)
                RecordValidator.validate(amountMinor, note, occurredAt)
                val updated =
                    current.copy(
                        categoryId = categoryId,
                        type = CategoryType.valueOf(category.type),
                        amountMinor = amountMinor,
                        note = note,
                        occurredAt = occurredAt,
                        updatedAt = clock.instant(),
                    )
                recordDao.update(updated.toEntity())
                updated
            }

        override suspend fun delete(id: String) {
            database.withTransaction {
                recordDao.delete(requireRecord(recordDao, id))
            }
        }

        override suspend fun restore(record: LedgerRecord) {
            database.withTransaction {
                requireCategory(categoryDao, record.categoryId)
                val now = clock.instant()
                recordDao.insert(
                    record
                        .copy(
                            createdAt = record.createdAt ?: now,
                            updatedAt = record.updatedAt ?: now,
                        ).toEntity(),
                )
            }
        }
    }

private suspend fun requireCategory(
    categoryDao: CategoryDao,
    categoryId: String,
) = categoryDao.getById(categoryId)
    ?: throw RecordRuleException(
        RecordRuleError.CATEGORY_NOT_FOUND,
        "分类不存在：$categoryId",
    )

private suspend fun requireRecord(
    recordDao: RecordDao,
    id: String,
) = recordDao.getById(id)
    ?: throw RecordRuleException(
        RecordRuleError.NOT_FOUND,
        "记录不存在：$id",
    )

private fun escapeLikePattern(value: String): String =
    value
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")
